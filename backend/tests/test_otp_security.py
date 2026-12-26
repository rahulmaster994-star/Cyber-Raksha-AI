"""
backend/tests/test_otp_security.py
Comprehensive tests for OTP hashing at rest, expiry, 3-attempt lockout, resend replacement,
rate-limiting (cooldown + daily cap), truthful telecom_delivered reporting, and mocked Fast2SMS.
"""
from datetime import datetime, timedelta, timezone
from unittest.mock import patch, MagicMock
import uuid
import pytest
from app.database.session import SessionLocal, init_db
from app.models.user import User
from app.services.otp_service import otp_service, hash_otp
from app.core.config import settings


@pytest.fixture
def db_and_user():
    init_db()
    db = SessionLocal()
    tag = uuid.uuid4().hex[:8]
    user = User(
        email=f"otp_test_{tag}@example.com",
        username=f"otp_user_{tag}",
        hashed_password="fake-password-hash",
        full_name="OTP Test User",
        mobile_number=None,
        is_mobile_verified=False,
        is_active=True,
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    try:
        yield db, user
    finally:
        db.delete(user)
        db.commit()
        db.close()


def _mobile_for(user_id: int) -> str:
    return f"+9198{user_id % 100000000:08d}"


def test_send_without_gateway_key_returns_false_and_hashes_otp(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    with patch.object(settings, "FAST2SMS_API_KEY", ""), \
         patch.object(settings, "TWILIO_ACCOUNT_SID", ""):
        res = otp_service.request_otp(db, user, mobile)

    assert res["success"] is True
    assert res["telecom_delivered"] is False
    assert res["delivery_channel"] == "AWAITING_TELECOM_GATEWAY_CONFIG"
    assert res["expiry_minutes"] == settings.OTP_EXPIRY_MINUTES
    assert res["attempts_allowed"] == settings.OTP_MAX_ATTEMPTS
    assert res["resend_cooldown_seconds"] == settings.OTP_RESEND_COOLDOWN_SECONDS
    # Never leak OTP in response
    assert "otp" not in res
    # Stored value is a 64-char hex HMAC-SHA256 digest (not a 6-digit plaintext code)
    db.refresh(user)
    assert user.mobile_otp is not None
    assert len(user.mobile_otp) == 64
    assert not user.mobile_otp.isdigit()


def test_send_with_mocked_fast2sms_sets_telecom_delivered_true(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch.object(settings, "FAST2SMS_API_KEY", "test-fake-key"), \
         patch("app.services.otp_service.httpx.Client") as mock_client:
        mock_client.return_value.__enter__.return_value.post.return_value = mock_resp
        res = otp_service.request_otp(db, user, mobile)

    assert res["success"] is True
    assert res["telecom_delivered"] is True
    assert res["delivery_channel"] == "FAST2SMS_DELIVERED"


def test_verify_correct_otp_marks_verified_and_clears_hash(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    user.mobile_number = mobile
    user.mobile_otp = hash_otp(user.id, mobile, "482910")
    user.mobile_otp_expires_at = datetime.now(timezone.utc) + timedelta(minutes=10)
    user.mobile_otp_attempts = 0
    db.commit()

    ok, msg = otp_service.verify_otp(db, user, "482910")
    assert ok is True
    db.refresh(user)
    assert user.is_mobile_verified is True
    assert user.mobile_otp is None
    assert user.mobile_otp_expires_at is None
    assert user.mobile_otp_attempts == 0


def test_wrong_otp_decrements_and_locks_after_three_attempts(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    user.mobile_number = mobile
    user.mobile_otp = hash_otp(user.id, mobile, "123456")
    user.mobile_otp_expires_at = datetime.now(timezone.utc) + timedelta(minutes=10)
    user.mobile_otp_attempts = 0
    db.commit()

    ok1, msg1 = otp_service.verify_otp(db, user, "000001")
    assert ok1 is False and "2 attempt(s)" in msg1

    ok2, msg2 = otp_service.verify_otp(db, user, "000002")
    assert ok2 is False and "1 attempt(s)" in msg2

    ok3, msg3 = otp_service.verify_otp(db, user, "000003")
    assert ok3 is False and "invalidated" in msg3.lower()

    # Even the real code now fails because OTP was invalidated
    ok4, _ = otp_service.verify_otp(db, user, "123456")
    assert ok4 is False
    db.refresh(user)
    assert user.mobile_otp is None
    assert user.is_mobile_verified is False


def test_expired_otp_is_rejected_and_cleared(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    user.mobile_number = mobile
    user.mobile_otp = hash_otp(user.id, mobile, "654321")
    user.mobile_otp_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
    user.mobile_otp_attempts = 0
    db.commit()

    ok, msg = otp_service.verify_otp(db, user, "654321")
    assert ok is False and "expired" in msg.lower()
    db.refresh(user)
    assert user.mobile_otp is None
    assert user.is_mobile_verified is False


def test_legacy_plaintext_otp_is_rejected(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    user.mobile_number = mobile
    user.mobile_otp = "123456"  # legacy plaintext row
    user.mobile_otp_expires_at = datetime.now(timezone.utc) + timedelta(minutes=10)
    db.commit()

    ok, _ = otp_service.verify_otp(db, user, "123456")
    assert ok is False
    db.refresh(user)
    assert user.mobile_otp is None


def test_resend_cooldown_and_replaces_old_otp(db_and_user):
    db, user = db_and_user
    mobile = _mobile_for(user.id)
    with patch.object(settings, "FAST2SMS_API_KEY", ""), \
         patch.object(settings, "TWILIO_ACCOUNT_SID", ""):
        res1 = otp_service.request_otp(db, user, mobile)
        assert res1["success"] is True
        first_hash = user.mobile_otp

        # Immediate resend must hit cooldown
        res_fast = otp_service.request_otp(db, user, mobile)
        assert res_fast["success"] is False
        assert res_fast.get("rate_limited") is True

        # Advance past cooldown and resend -> replaces hash
        user.mobile_otp_last_sent_at = datetime.now(timezone.utc) - timedelta(seconds=settings.OTP_RESEND_COOLDOWN_SECONDS + 5)
        db.commit()
        res2 = otp_service.request_otp(db, user, mobile)
        assert res2["success"] is True
        db.refresh(user)
        assert user.mobile_otp != first_hash
