"""
Tests for Live Feed & Anonymised Public Aggregate Summary endpoints.
"""
from fastapi.testclient import TestClient

from app.main import app
from app.core.config import settings
from app.database.session import SessionLocal, init_db
from app.models.security_event import SecurityEvent


client = TestClient(app)


def test_public_live_summary_is_anonymised_aggregate_only():
    init_db()
    db = SessionLocal()
    try:
        db.add(SecurityEvent(
            event_type="MALICIOUS_DOMAIN_BLOCKED",
            severity="CRITICAL",
            source_component="ANDROID_DNS_VPN",
            description="Blocked test indicator",
            raw_payload='{"device_id":"secret-dev-999","phone":"+919876543210"}',
        ))
        db.commit()
    finally:
        db.close()

    res = client.get("/api/v1/public/live-summary")
    assert res.status_code == 200
    body = res.json()
    assert body["anonymised"] is True
    assert body["supported_languages_count"] == 24
    assert body["blocked_total"] >= 1
    assert isinstance(body["feature_modules"], list) and len(body["feature_modules"]) >= 8

    # Assert zero PII / device / message fields leak into public summary
    serialized = str(body)
    assert "secret-dev-999" not in serialized
    assert "+919876543210" not in serialized
    assert "raw_payload" not in body
    assert "device_id" not in body
    assert "events" not in body


def test_admin_live_feed_requires_admin_auth():
    assert client.get("/api/v1/admin/live-feed").status_code == 401

    headers = {"X-Admin-Key": settings.ADMIN_SECRET_KEY}
    res = client.get("/api/v1/admin/live-feed?limit=10", headers=headers)
    assert res.status_code == 200
    body = res.json()
    assert "events" in body and isinstance(body["events"], list)
    if body["events"]:
        ev = body["events"][0]
        assert ev["action_taken"] in ("BLOCKED", "WARNED", "ALLOWED")
        assert "event_type" in ev and "severity" in ev and "source_component" in ev
