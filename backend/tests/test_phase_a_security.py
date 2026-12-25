"""
Phase A & Correction Verification Tests:
- Backend auth enforcement & cross-user isolation on notifications, complaints, jobs, privacy
- Main SmsAnalysisService DLT allowlist & genuine bank/OTP/KYC false-positive suppression
- KeypadService pattern keys present
"""
from datetime import datetime, timezone, timedelta
import uuid

from fastapi.testclient import TestClient

from app.main import app
from app.database.session import SessionLocal, init_db
from app.models.user import User
from app.models.device import Device
from app.models.notification import Notification
from app.models.complaint import CybercrimeComplaint
from app.models.analysis_history import AnalysisHistory
from app.models.incident import UserProtectionSetting
from app.core.auth_utils import create_access_token
from app.services.sms_analysis_service import SmsAnalysisService


client = TestClient(app)


def _make_user_and_token(label: str):
    init_db()
    db = SessionLocal()
    try:
        suffix = uuid.uuid4().hex[:8]
        user = User(
            email=f"{label}_{suffix}@example.com",
            username=f"{label}_{suffix}",
            full_name=f"Test {label}",
            hashed_password="hashed_password_placeholder",
            is_active=True,
            role="user",
        )
        db.add(user)
        db.commit()
        db.refresh(user)
        token = create_access_token({"sub": user.id, "role": "user", "username": user.username})
        headers = {"Authorization": f"Bearer {token}"}
        return user.id, headers
    finally:
        db.close()


def _attach_device(user_id: int, label: str) -> str:
    db = SessionLocal()
    try:
        dev_id = f"dev-{label}-{uuid.uuid4().hex[:12]}"
        dev = Device(
            device_id=dev_id,
            user_id=user_id,
            device_name=f"Phone {label}",
            status="ACTIVE",
        )
        db.add(dev)
        db.commit()
        return dev_id
    finally:
        db.close()


def test_phase_a_auth_enforced_on_privacy_settings():
    assert client.get("/api/v1/privacy/settings").status_code == 401
    assert client.patch("/api/v1/privacy/settings", json={"data_retention_days": 30}).status_code == 401
    assert client.delete("/api/v1/privacy/history").status_code == 401
    assert client.post("/api/v1/privacy/cleanup-expired").status_code == 401


def test_phase_a_auth_enforced_on_notifications_all():
    assert client.get("/api/v1/notifications").status_code == 401
    assert client.get("/api/v1/notifications/unread-count").status_code == 401
    assert client.patch("/api/v1/notifications/999999/read").status_code == 401
    assert client.delete("/api/v1/notifications/999999").status_code == 401
    assert client.get("/api/v1/notifications/preferences").status_code == 401
    assert client.put("/api/v1/notifications/preferences", json={"min_severity": "HIGH"}).status_code == 401
    assert client.post("/api/v1/notifications/read-all").status_code == 401
    assert client.delete("/api/v1/notifications").status_code == 401


def test_phase_a_notifications_cross_user_isolation():
    user_a, headers_a = _make_user_and_token("notif_a")
    user_b, headers_b = _make_user_and_token("notif_b")
    dev_a = _attach_device(user_a, "a")
    dev_b = _attach_device(user_b, "b")

    db = SessionLocal()
    try:
        nb = Notification(
            device_id=dev_b,
            title="User B Private Alert",
            message="Secret alert for B",
            severity="HIGH",
            category="SECURITY_ALERT",
            is_read=False,
        )
        db.add(nb)
        db.commit()
        db.refresh(nb)
        notif_b_id = nb.id
    finally:
        db.close()

    # User A cannot see B's notification in list or unread count
    res_list_a = client.get("/api/v1/notifications", headers=headers_a)
    assert res_list_a.status_code == 200
    assert all(item["id"] != notif_b_id for item in res_list_a.json()["items"])

    res_dev_b = client.get(f"/api/v1/notifications?device_id={dev_b}", headers=headers_a)
    assert res_dev_b.status_code == 403

    # User A cannot mark-read or delete B's notification
    assert client.patch(f"/api/v1/notifications/{notif_b_id}/read", headers=headers_a).status_code == 403
    assert client.delete(f"/api/v1/notifications/{notif_b_id}", headers=headers_a).status_code == 403

    # User B can mark-read and delete their own notification
    assert client.patch(f"/api/v1/notifications/{notif_b_id}/read", headers=headers_b).status_code == 200
    assert client.delete(f"/api/v1/notifications/{notif_b_id}", headers=headers_b).status_code == 200
    _ = dev_a


def test_phase_a_auth_enforced_on_feedback_jobs_monitoring_feeds():
    assert client.post("/api/v1/feedback/submit", json={"feedback_category": "FALSE_POSITIVE"}).status_code == 401
    assert client.get("/api/v1/feedback/history").status_code == 401
    assert client.post("/api/v1/jobs/submit", json={"job_type": "URL_ANALYSIS", "url": "https://example.com"}).status_code == 401
    assert client.get("/api/v1/jobs").status_code == 401
    assert client.get("/api/v1/monitoring/health/detailed").status_code == 401
    assert client.get("/api/v1/monitoring/metrics").status_code == 401
    assert client.get("/api/v1/monitoring/models").status_code == 401
    assert client.get("/api/v1/monitoring/feeds").status_code == 401
    assert client.post("/api/v1/intel/feed/update").status_code == 401
    assert client.post("/api/v1/intel/scheduler/trigger").status_code == 401


def test_phase_a_complaints_auth_and_cross_user_isolation():
    # Anonymous cannot draft, read, ack, or patch
    assert client.post("/api/v1/complaints/draft", json={
        "complaint_category": "FINANCIAL_FRAUD",
        "description": "Test complaint description text",
        "financial_loss_inr": 100.0,
    }).status_code == 401
    assert client.get("/api/v1/complaints/CR-CMP-2026-NONEXIST").status_code == 401
    assert client.post("/api/v1/complaints/CR-CMP-2026-NONEXIST/ack", json={"official_ack_number": "123456"}).status_code == 401
    assert client.patch("/api/v1/complaints/CR-CMP-2026-NONEXIST/status", json={"status": "CLOSED"}).status_code == 401

    user_a, headers_a = _make_user_and_token("cmp_a")
    _, headers_b = _make_user_and_token("cmp_b")

    create_res = client.post("/api/v1/complaints/draft", json={
        "complaint_category": "FINANCIAL_FRAUD",
        "description": "Scam transfer report for user A",
        "financial_loss_inr": 5000.0,
    }, headers=headers_a)
    assert create_res.status_code == 201
    cmp_id = create_res.json()["complaint_id"]
    assert create_res.json()["user_id"] == user_a

    # User B denied on User A's complaint
    assert client.get(f"/api/v1/complaints/{cmp_id}", headers=headers_b).status_code == 403
    assert client.post(f"/api/v1/complaints/{cmp_id}/ack", json={"official_ack_number": "ACK999"}, headers=headers_b).status_code == 403

    # Unowned (user_id=None) complaint is also denied to regular users
    unowned_id = f"CR-CMP-2026-{uuid.uuid4().hex[:8].upper()}"
    db = SessionLocal()
    try:
        db.add(CybercrimeComplaint(
            complaint_id=unowned_id,
            user_id=None,
            complaint_category="FINANCIAL_FRAUD",
            description="Legacy unowned complaint",
            financial_loss_inr=0.0,
            status="DRAFT",
        ))
        db.commit()
    finally:
        db.close()

    assert client.get(f"/api/v1/complaints/{unowned_id}", headers=headers_a).status_code == 403
    assert client.post(f"/api/v1/complaints/{unowned_id}/ack", json={"official_ack_number": "ACK000"}, headers=headers_a).status_code == 403


def test_phase_a_jobs_cross_user_isolation():
    _, headers_a = _make_user_and_token("job_a")
    _, headers_b = _make_user_and_token("job_b")

    submit = client.post(
        "/api/v1/jobs/submit",
        json={"job_type": "URL_ANALYSIS", "url": "https://example.com"},
        headers=headers_a,
    )
    assert submit.status_code == 202
    job_id = submit.json()["job_id"]

    # User A sees own job
    assert client.get(f"/api/v1/jobs/{job_id}", headers=headers_a).status_code == 200

    # User B cannot view, stream, list, or cancel User A's job
    assert client.get(f"/api/v1/jobs/{job_id}", headers=headers_b).status_code == 403
    assert client.get(f"/api/v1/jobs/{job_id}/stream", headers=headers_b).status_code == 403
    assert client.post(f"/api/v1/jobs/{job_id}/cancel", headers=headers_b).status_code == 403
    list_b = client.get("/api/v1/jobs", headers=headers_b).json()["jobs"]
    assert all(j["job_id"] != job_id for j in list_b)


def test_phase_a_privacy_history_per_user_scoping():
    user_a, headers_a = _make_user_and_token("priv_a")
    user_b, headers_b = _make_user_and_token("priv_b")

    db = SessionLocal()
    try:
        old_ts = datetime.now(timezone.utc) - timedelta(days=45)
        rec_a = AnalysisHistory(user_id=user_a, module_code="PHISHING", target_identifier="a.example", status="COMPLETED", created_at=old_ts)
        rec_b = AnalysisHistory(user_id=user_b, module_code="PHISHING", target_identifier="b.example", status="COMPLETED", created_at=old_ts)
        db.add_all([rec_a, rec_b])
        db.add(UserProtectionSetting(user_id=str(user_a), data_retention_days=30))
        db.commit()
        db.refresh(rec_a)
        db.refresh(rec_b)
        id_b = rec_b.id
    finally:
        db.close()

    # User A cannot delete User B's record
    assert client.delete(f"/api/v1/privacy/history/{id_b}", headers=headers_a).status_code == 403

    # User A cleanup-expired uses User A's 30-day setting and leaves User B's record untouched
    clean = client.post("/api/v1/privacy/cleanup-expired", headers=headers_a)
    assert clean.status_code == 200
    assert clean.json()["retention_days_limit"] == 30
    assert clean.json()["purged_records_count"] >= 1

    db = SessionLocal()
    try:
        assert db.query(AnalysisHistory).filter(AnalysisHistory.id == id_b).first() is not None
    finally:
        db.close()

    # User B can delete their own record
    assert client.delete(f"/api/v1/privacy/history/{id_b}", headers=headers_b).status_code == 200


def test_phase_a_main_sms_analysis_dlt_suppression():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    try:
        genuine = svc.analyze_sms(
            db=db,
            device_id="test-dev-dlt",
            message_text="482910 is your OTP for SBI netbanking login. Do not share this OTP with anyone.",
            sender="AD-SBIINB",
        )
        assert genuine["risk_level"] == "SAFE"
        assert genuine["fraud_category"] == "BENIGN"

        scam = svc.analyze_sms(
            db=db,
            device_id="test-dev-dlt",
            message_text="Urgent! Your SBI account is blocked. Share your OTP 482910 immediately at http://sbi-kyc-verify.xyz",
            sender="+919876543210",
        )
        assert scam["risk_level"] in ("HIGH", "CRITICAL")
        assert scam["risk_score"] >= 60.0
    finally:
        db.close()


def test_phase_a_keypad_pattern_keys_present():
    assert len(SmsAnalysisService.UTILITY_PATTERNS) >= 3
    assert "BANKING_FRAUD" in SmsAnalysisService.PATTERNS
    assert "LOTTERY_SCAM" in SmsAnalysisService.PATTERNS
    assert len(SmsAnalysisService.URGENCY_KEYWORDS) >= 5
