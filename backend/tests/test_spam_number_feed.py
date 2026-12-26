"""Spam-call number feed: FTC DNC ingestion, expiry, dispute/authority guards, sync auth."""
import hashlib
from collections import Counter
from datetime import datetime, timedelta, timezone
from unittest.mock import patch

import pytest

from app.core.config import settings
from app.models.device import Device
from app.models.phone_reputation import PhoneReputation
from app.services.phone_reputation_service import phone_reputation_service
from app.services.spam_number_feed_service import (
    SOURCE_FTC, ingest_counts, ingest_ftc_dnc, list_spam_numbers,
    normalize_us_number, parse_ftc_csv,
)

NUMBERS = ["+12028670101", "+12028670102", "+12028670103", "+12028670104", "+12028670105"]
DEVICE_ID = "spam-feed-test-device-0001"
TOKEN = "spam-feed-test-token-0123456789"


@pytest.fixture(autouse=True)
def cleanup(db_session):
    yield
    db_session.query(PhoneReputation).filter(PhoneReputation.phone_number.in_(NUMBERS)).delete(synchronize_session=False)
    db_session.query(Device).filter(Device.device_id == DEVICE_ID).delete(synchronize_session=False)
    db_session.commit()


def test_normalize_us_number_rejects_invalid_and_tollfree():
    assert normalize_us_number("202-867-0101") == "+12028670101"
    assert normalize_us_number("1 (202) 867-0101") == "+12028670101"
    assert normalize_us_number("911") is None
    assert normalize_us_number("800-867-0101") is None  # toll-free: spoofing risk
    assert normalize_us_number("12345") is None
    assert normalize_us_number("202-555-0101") is None


def test_parse_and_threshold_cap_high_with_expiry(db_session):
    header = "Created_Date,Company_Phone_Number,Subject,Recorded_Message_Y_N\n"
    rows = "".join(f"2026-12-24,2028670101,Impersonation,Y\n" for _ in range(6))
    rows += "".join(f"2026-12-24,2028670102,Debt,Y\n" for _ in range(3))  # below threshold
    counts, subjects, total = parse_ftc_csv(header + rows)
    assert total == 9 and counts["+12028670101"] == 6
    now = datetime.now(timezone.utc)
    stats = ingest_counts(db_session, counts, subjects, source_reference="test", now=now)
    assert stats["added"] == 1 and stats["below_threshold"] == 1
    rec = db_session.query(PhoneReputation).filter_by(phone_number="+12028670101").one()
    assert rec.risk_level == "HIGH"  # never CRITICAL from unverified complaints
    assert rec.is_verified_authority is False and rec.source == SOURCE_FTC
    assert rec.fraud_category == "IMPERSONATION"
    assert rec.expires_at is not None and rec.is_active is True
    assert "Federal Trade Commission" in rec.notes


def test_expired_and_inactive_records_do_not_warn(db_session):
    now = datetime.now(timezone.utc)
    ingest_counts(db_session, Counter({"+12028670101": 9}), now=now)
    rec = db_session.query(PhoneReputation).filter_by(phone_number="+12028670101").one()
    rec.expires_at = now - timedelta(days=1)
    db_session.commit()
    result = phone_reputation_service.check_number(db_session, "+12028670101")
    assert result["risk_level"] == "UNKNOWN"
    sync = list_spam_numbers(db_session)
    assert "+12028670101" not in [n["phone_number"] for n in sync["numbers"]]


def test_authority_and_disputed_records_never_overwritten(db_session):
    now = datetime.now(timezone.utc)
    db_session.add_all([
        PhoneReputation(phone_number="+12028670103", risk_level="CRITICAL", source="GOV_DATABASE",
                        is_verified_authority=True, report_count=1, confidence_score=0.95,
                        created_at=now, last_reported_at=now, last_decay_at=now, is_active=True),
        PhoneReputation(phone_number="+12028670104", risk_level="LOW", source=SOURCE_FTC,
                        is_verified_authority=False, report_count=8, confidence_score=0.2,
                        dispute_count=2, created_at=now, last_reported_at=now,
                        last_decay_at=now, is_active=False),
    ])
    db_session.commit()
    stats = ingest_counts(db_session, Counter({"+12028670103": 20, "+12028670104": 20}), now=now)
    assert stats["skipped_authority"] == 1 and stats["skipped_disputed"] == 1
    auth = db_session.query(PhoneReputation).filter_by(phone_number="+12028670103").one()
    assert auth.risk_level == "CRITICAL" and auth.source == "GOV_DATABASE"
    disputed = db_session.query(PhoneReputation).filter_by(phone_number="+12028670104").one()
    assert disputed.is_active is False and disputed.risk_level == "LOW"


def test_ingest_ftc_fallback_dates_and_log(db_session):
    csv_text = "Company_Phone_Number,Subject\n" + "2028670105,Robocall\n" * 5
    calls = []

    def fetcher(url):
        calls.append(url)
        if len(calls) <= 2:
            raise OSError("404 weekend/holiday")
        return csv_text

    result = ingest_ftc_dnc(db_session, force=True, fetcher=fetcher)
    assert result["status"] == "SUCCESS" and result["added"] >= 1
    assert len(result["files"]) >= 1


def _make_device(db_session):
    db_session.add(Device(device_id=DEVICE_ID, device_name="SpamFeedTest", status="ACTIVE",
                          device_token_hash=hashlib.sha256(TOKEN.encode()).hexdigest()))
    db_session.commit()


def test_spam_numbers_sync_requires_device_auth(client, db_session):
    now = datetime.now(timezone.utc)
    ingest_counts(db_session, Counter({"+12028670101": 7}), now=now)
    # Unknown device rejected
    assert client.get("/api/v1/mobile/spam-numbers", params={"device_id": "unknown-device-000000"}).status_code == 404
    _make_device(db_session)
    # Missing token rejected
    assert client.get("/api/v1/mobile/spam-numbers", params={"device_id": DEVICE_ID}).status_code == 401
    res = client.get("/api/v1/mobile/spam-numbers", params={"device_id": DEVICE_ID, "limit": 100},
                     headers={"X-Device-Token": TOKEN})
    assert res.status_code == 200
    body = res.json()
    mine = [n for n in body["numbers"] if n["phone_number"] == "+12028670101"]
    assert mine and mine[0]["risk_level"] == "HIGH" and mine[0]["expires_at"]
    assert "Federal Trade Commission" in body["attribution"]


def test_admin_ingest_trigger_requires_admin(client):
    assert client.post("/api/v1/intel/spam-numbers/ingest").status_code in (401, 403)
    with patch("app.services.spam_number_feed_service.ingest_ftc_dnc",
               return_value={"status": "SUCCESS", "added": 0}) as mock_ingest:
        res = client.post("/api/v1/intel/spam-numbers/ingest",
                          headers={"X-Admin-Key": settings.ADMIN_SECRET_KEY})
    assert res.status_code == 200 and mock_ingest.called
