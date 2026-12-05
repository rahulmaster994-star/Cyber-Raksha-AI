"""
Cyber Raksha AI - Website & Link Protection End-to-End Tests
Tests legitimate URLs, controlled phishing/Punycode/IP vectors, SSRF/scheme rejection,
privacy-safe logging, and Admin Control Room synchronization.
"""
import uuid
from fastapi.testclient import TestClient

from app.main import app
from app.core.config import settings
from app.database.session import init_db

init_db()
client = TestClient(app)
ADMIN_HEADERS = {"X-Admin-Key": settings.ADMIN_SECRET_KEY}


def _register_test_device():
    dev_id = str(uuid.uuid4())
    res = client.post(
        "/api/v1/devices/register",
        json={
            "device_id": dev_id,
            "device_name": "WebProtectionTest Pixel",
            "app_version": "1.0.0",
            "manufacturer": "Google",
            "android_version": "Android 14",
        },
    )
    assert res.status_code == 200
    token = res.json()["device_token"]
    return dev_id, {"X-Device-Token": token}


def test_legitimate_urls_analyzed():
    dev_id, headers = _register_test_device()
    for url in ["https://google.com", "https://github.com", "https://wikipedia.org"]:
        res = client.post(
            "/api/v1/mobile/analyze-url",
            headers=headers,
            json={"device_id": dev_id, "url": url},
        )
        assert res.status_code == 200, res.text
        data = res.json()
        assert data["analysis_id"].startswith("URL-")
        assert data["is_https"] is True
        assert data["risk_classification"] in ("SAFE", "LOW_RISK", "UNKNOWN")
        assert 0.0 <= data["risk_score"] <= 100.0


def test_controlled_phishing_punycode_and_ip_vectors():
    dev_id, headers = _register_test_device()

    # 1. Reserved .invalid deceptive banking URL
    res_phish = client.post(
        "/api/v1/mobile/analyze-url",
        headers=headers,
        json={"device_id": dev_id, "url": "https://sbi-kyc-update.invalid/login?token=secret123"},
    )
    assert res_phish.status_code == 200
    d_phish = res_phish.json()
    assert d_phish["risk_score"] >= 20.0
    assert "secret123" not in d_phish["sanitized_url"]
    assert len(d_phish["detection_reasons"]) >= 1

    # 2. Punycode test vector
    res_puny = client.post(
        "/api/v1/mobile/analyze-url",
        headers=headers,
        json={"device_id": dev_id, "url": "https://xn--pypal-4ve.invalid/signin"},
    )
    assert res_puny.status_code == 200
    assert res_puny.json()["has_punycode"] is True

    # 3. IP-based URL test vector
    res_ip = client.post(
        "/api/v1/mobile/analyze-url",
        headers=headers,
        json={"device_id": dev_id, "url": "http://198.51.100.42/verify-bank-account"},
    )
    assert res_ip.status_code == 200
    d_ip = res_ip.json()
    assert d_ip["has_ip_address"] is True
    assert d_ip["is_https"] is False
    assert d_ip["risk_classification"] in ("MEDIUM_RISK", "HIGH_RISK", "CRITICAL")


def test_dangerous_schemes_and_ssrf_rejected():
    dev_id, headers = _register_test_device()

    for bad_url in [
        "javascript:alert(1)",
        "file:///etc/passwd",
        "http://127.0.0.1:8000/admin",
        "http://169.254.169.254/latest/meta-data",
    ]:
        res = client.post(
            "/api/v1/mobile/analyze-url",
            headers=headers,
            json={"device_id": dev_id, "url": bad_url},
        )
        assert res.status_code == 400, f"Expected 400 for {bad_url}, got {res.status_code}"


def test_device_auth_and_admin_sync():
    dev_id, headers = _register_test_device()

    # Unauthenticated device request must fail
    unauth = client.post(
        "/api/v1/mobile/analyze-url",
        json={"device_id": dev_id, "url": "https://example.com"},
    )
    assert unauth.status_code == 401

    # Analyze a deceptive URL to generate a security event
    res = client.post(
        "/api/v1/mobile/analyze-url",
        headers=headers,
        json={"device_id": dev_id, "url": "http://198.51.100.42/sbi-kyc-update"},
    )
    assert res.status_code == 200

    # Ordinary device token cannot access Admin Website Protection dashboard
    forbidden = client.get("/api/v1/admin/protection/browser", headers=headers)
    assert forbidden.status_code == 401

    # Admin receives the telemetry
    admin_res = client.get("/api/v1/admin/protection/browser", headers=ADMIN_HEADERS)
    assert admin_res.status_code == 200
    body = admin_res.json()
    assert body["stats"]["total_url_analyses"] >= 1
    matching = [e for e in body["recent_events"] if e["device_id"] == dev_id]
    assert len(matching) >= 1

    # Admin false-positive / confirmation review works and is audited
    ev_id = matching[0]["event_id"]
    rev_res = client.patch(
        f"/api/v1/admin/protection/browser/events/{ev_id}/review?verification_status=CONFIRMED_MALICIOUS",
        headers=ADMIN_HEADERS,
    )
    assert rev_res.status_code == 200
    assert rev_res.json()["verification_status"] == "CONFIRMED_MALICIOUS"
