"""
Cyber Raksha AI - End-to-End SOC Control Room Integration Tests
Verifies all 7 acceptance criteria from Android/App -> Backend -> Database -> Private Admin SOC.
"""
import uuid
import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.core.config import settings
from app.database.session import init_db

init_db()
client = TestClient(app)
ADMIN_HEADERS = {"X-Admin-Key": settings.ADMIN_SECRET_KEY}


def test_e2e_android_to_soc_lifecycle():
    unique = uuid.uuid4().hex[:8]
    username = f"citizen_{unique}"
    email = f"citizen_{unique}@example.com"
    password = "SecureCitizenPass123!"
    device_id = str(uuid.uuid4())

    # TEST 1: User registers (simulating Android APK registration)
    reg_res = client.post(
        "/api/v1/auth/register",
        json={
            "email": email,
            "username": username,
            "password": password,
            "full_name": f"Test Citizen {unique}",
            "mobile_number": "9876543210",
            "consent_given": True,
        },
    )
    assert reg_res.status_code == 201, reg_res.text
    user_token = reg_res.json()["access_token"]
    user_id = reg_res.json()["user_id"]
    user_headers = {"Authorization": f"Bearer {user_token}"}

    # Verify user automatically appears in Admin Control Room
    users_res = client.get(f"/api/v1/admin/users?search={username}", headers=ADMIN_HEADERS)
    assert users_res.status_code == 200
    found_users = [u for u in users_res.json()["users"] if u["username"] == username]
    assert len(found_users) == 1
    assert found_users[0]["last_login"] is not None

    # TEST 7: Admin isolation - normal user token MUST NOT access admin endpoints
    unauth_res = client.get("/api/v1/admin/users", headers=user_headers)
    assert unauth_res.status_code == 401
    unauth_ov = client.get("/api/v1/admin/overview", headers=user_headers)
    assert unauth_ov.status_code == 401

    # TEST 2: User logs in -> last_login updates
    first_login = found_users[0]["last_login"]
    login_res = client.post(
        "/api/v1/auth/login",
        json={"identifier": username, "password": password},
    )
    assert login_res.status_code == 200
    detail_res = client.get(f"/api/v1/admin/users/{user_id}", headers=ADMIN_HEADERS)
    assert detail_res.status_code == 200
    assert detail_res.json()["user"]["username"] == username
    assert detail_res.json()["user"]["last_login"] >= first_login

    # TEST 3: Register device with authenticated user -> user-device association appears in SOC
    dev_res = client.post(
        "/api/v1/devices/register",
        headers=user_headers,
        json={
            "device_id": device_id,
            "device_name": "Pixel 8 Test",
            "app_version": "1.0.0",
            "manufacturer": "Google",
            "android_version": "Android 14",
        },
    )
    assert dev_res.status_code == 200
    assert dev_res.json()["user_id"] == user_id

    admin_devs = client.get(f"/api/v1/admin/devices?search={device_id}", headers=ADMIN_HEADERS)
    assert admin_devs.status_code == 200
    matched_devs = [d for d in admin_devs.json()["devices"] if d["device_id"] == device_id]
    assert len(matched_devs) == 1
    assert matched_devs[0]["user_id"] == user_id
    assert matched_devs[0]["username"] == username
    assert matched_devs[0]["manufacturer"] == "Google"

    # TEST 4: Generate real security event -> appears in SOC & protection dashboards
    ev_res = client.post(
        "/api/v1/security/events",
        json={
            "event_type": "SMS_FRAUD_DETECTED",
            "severity": "HIGH",
            "source_component": "ANDROID_APP",
            "device_id": device_id,
            "threat_indicator": "http://fake-kyc-update.xyz",
            "risk_score": 88.0,
            "detection_reason": "Urgency + suspicious KYC URL",
            "description": "Suspicious KYC SMS detected on device",
        },
    )
    assert ev_res.status_code == 201
    sms_dash = client.get("/api/v1/admin/protection/sms", headers=ADMIN_HEADERS)
    assert sms_dash.status_code == 200
    assert any(e["device_id"] == device_id for e in sms_dash.json()["recent_events"])

    # TEST 5: Submit complaint -> appears in Admin Control Room
    cmp_res = client.post(
        "/api/v1/complaints/draft",
        headers=user_headers,
        json={
            "complaint_category": "DIGITAL_ARREST",
            "suspect_identifier": "+919999988888",
            "financial_loss_inr": 25000.0,
            "description": "Caller impersonated CBI officer and demanded immediate transfer.",
            "device_id": device_id,
        },
    )
    assert cmp_res.status_code == 201
    complaint_id = cmp_res.json()["complaint_id"]

    admin_cmps = client.get(f"/api/v1/admin/complaints?search={complaint_id}", headers=ADMIN_HEADERS)
    assert admin_cmps.status_code == 200
    assert any(c["complaint_id"] == complaint_id for c in admin_cmps.json()["complaints"])

    # TEST 6: Admin updates complaint -> reflected in user's complaint endpoint
    upd_res = client.patch(
        f"/api/v1/admin/complaints/{complaint_id}",
        headers=ADMIN_HEADERS,
        json={
            "status": "INVESTIGATING",
            "assigned_admin": "admin",
            "official_notes": "Escalated to cyber cell desk.",
        },
    )
    assert upd_res.status_code == 200
    assert upd_res.json()["status"] == "INVESTIGATING"

    user_cmps = client.get("/api/v1/complaints", headers=user_headers)
    assert user_cmps.status_code == 200
    matched_cmp = [c for c in user_cmps.json() if c["complaint_id"] == complaint_id]
    assert len(matched_cmp) == 1
    assert matched_cmp[0]["status"] == "INVESTIGATING"

    # Additional SOC endpoints: Notifications, APK Releases, Analytics, Global Search, Settings, Protection
    notif_res = client.post(
        "/api/v1/admin/notifications/send",
        headers=ADMIN_HEADERS,
        json={
            "title": f"Security Advisory {unique}",
            "message": "Beware of fake KYC calls.",
            "severity": "HIGH",
            "category": "SECURITY_ALERT",
        },
    )
    assert notif_res.status_code == 201

    apk_res = client.post(
        "/api/v1/admin/apk-releases",
        headers=ADMIN_HEADERS,
        json={
            "version_name": f"1.0.{unique[:4]}",
            "version_code": 999,
            "release_notes": "Security patch release",
            "download_url": "https://github.com/rahulmaster994-star/Cyber-Raksha-AI/releases",
            "status": "ACTIVE",
        },
    )
    assert apk_res.status_code == 201

    assert client.get("/api/v1/admin/analytics?days=7", headers=ADMIN_HEADERS).status_code == 200
    assert client.get(f"/api/v1/admin/search?q={username}", headers=ADMIN_HEADERS).status_code == 200
    assert client.get("/api/v1/admin/settings", headers=ADMIN_HEADERS).status_code == 200
    assert client.get("/api/v1/admin/protection/calls", headers=ADMIN_HEADERS).status_code == 200
    assert client.get("/api/v1/admin/protection/browser", headers=ADMIN_HEADERS).status_code == 200
    assert client.get("/api/v1/admin/protection/whatsapp", headers=ADMIN_HEADERS).status_code == 200
