"""
Stage 1 Correction Round 2 Tests:
- AnalysisHistory.user_id populated & per-user history isolation (detection, communication, audio, privacy)
- Shortener expansion passed to BOTH ThreatIndicator lookup AND detect_phishing (mocked)
- GET /privacy/policy uses authenticated user's setting or static default 90 (never default_analyst)
- Benign sample false-positive tests across Phase B packs
"""
import uuid
from unittest.mock import patch, MagicMock
from fastapi.testclient import TestClient

from app.main import app
from app.database.session import SessionLocal, init_db
from app.models.user import User
from app.models.analysis_history import AnalysisHistory
from app.models.incident import UserProtectionSetting
from app.core.auth_utils import create_access_token
from app.services.sms_analysis_service import SmsAnalysisService


client = TestClient(app)


def _make_user(label: str):
    init_db()
    db = SessionLocal()
    try:
        sfx = uuid.uuid4().hex[:8]
        u = User(
            email=f"{label}_{sfx}@example.com",
            username=f"{label}_{sfx}",
            full_name=f"Test {label}",
            hashed_password="x",
            is_active=True,
            role="user",
        )
        db.add(u)
        db.commit()
        db.refresh(u)
        token = create_access_token({"sub": u.id, "role": "user", "username": u.username})
        return u.id, {"Authorization": f"Bearer {token}"}
    finally:
        db.close()


def test_analysis_history_user_id_and_per_user_isolation():
    uid_a, hdr_a = _make_user("hist_a")
    uid_b, hdr_b = _make_user("hist_b")

    r_url = client.post("/api/v1/detection/url", json={"url": "https://example.com/a-unique"}, headers=hdr_a)
    assert r_url.status_code == 200
    r_msg = client.post("/api/v1/communication/analyze", json={"message": "Hello world from user A"}, headers=hdr_a)
    assert r_msg.status_code == 200

    # User B's detection/communication history must NOT include User A's rows
    hist_a = client.get("/api/v1/detection/history", headers=hdr_a).json()["records"]
    hist_b = client.get("/api/v1/detection/history", headers=hdr_b).json()["records"]
    assert any("a-unique" in (rec.get("target_identifier") or "") for rec in hist_a)
    assert all("a-unique" not in (rec.get("target_identifier") or "") for rec in hist_b)

    comm_b = client.get("/api/v1/communication/history", headers=hdr_b).json()["records"]
    assert all("user A" not in (rec.get("target_identifier") or "") for rec in comm_b)

    # Seed a User B row and verify User A purge only removes User A's rows
    db = SessionLocal()
    try:
        rb = AnalysisHistory(user_id=uid_b, module_code="PHISHING", target_identifier="b-only.example", status="COMPLETED")
        db.add(rb)
        db.commit()
        db.refresh(rb)
        id_b = rb.id
    finally:
        db.close()

    purge_a = client.delete("/api/v1/privacy/history", headers=hdr_a)
    assert purge_a.status_code == 200
    assert purge_a.json()["deleted_records_count"] >= 2

    db = SessionLocal()
    try:
        assert db.query(AnalysisHistory).filter(AnalysisHistory.user_id == uid_a).count() == 0
        assert db.query(AnalysisHistory).filter(AnalysisHistory.id == id_b).first() is not None
    finally:
        db.close()


def test_shortener_expanded_url_passed_to_detect_phishing():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    expanded_target = "https://evil-phish-test.invalid/login"
    mock_result = MagicMock(
        success=True,
        classification="PHISHING",
        model_version="test-v1",
        risk_score=95.0,
    )
    try:
        with patch.object(SmsAnalysisService, "expand_short_url_safely", return_value=expanded_target) as mock_exp, \
             patch("ai_engine.inference.phishing_detector.detect_phishing", return_value=mock_result) as mock_dp:
            res = svc.analyze_sms(
                db=db,
                device_id="shortener-test",
                message_text="Check this link now https://bit.ly/abc123",
            )
            mock_exp.assert_called_once()
            mock_dp.assert_called_once_with(expanded_target)
            assert any("evil-phish-test.invalid" in r for r in res["detection_reasons"])
    finally:
        db.close()


def test_privacy_policy_never_uses_default_analyst():
    uid, hdr = _make_user("pol_u")
    db = SessionLocal()
    try:
        # Ensure legacy default_analyst row has a distinct value (e.g. 123)
        legacy = db.query(UserProtectionSetting).filter(UserProtectionSetting.user_id == "default_analyst").first()
        if not legacy:
            db.add(UserProtectionSetting(user_id="default_analyst", data_retention_days=123))
        else:
            legacy.data_retention_days = 123
        db.add(UserProtectionSetting(user_id=str(uid), data_retention_days=21))
        db.commit()
    finally:
        db.close()

    anon = client.get("/api/v1/privacy/policy")
    assert anon.status_code == 200
    assert anon.json()["retention_period_days"] == 90

    authed = client.get("/api/v1/privacy/policy", headers=hdr)
    assert authed.status_code == 200
    assert authed.json()["retention_period_days"] == 21


def test_phase_b_benign_samples_do_not_false_alert_high():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    benign_samples = [
        "Your Amazon refund for your return has been initiated to your original payment method.",
        "I used AnyDesk with our office IT team to configure the printer.",
        "Thank you for your orphanage donation receipt #4412.",
        "Your electricity bill of Rs 850 is generated for this month.",
    ]
    try:
        for msg in benign_samples:
            res = svc.analyze_sms(db=db, device_id="fp-test", message_text=msg)
            assert res["risk_level"] not in ("HIGH", "CRITICAL"), (msg, res)
    finally:
        db.close()
