"""
Cyber Raksha AI - Private Security Operations Center (SOC) Admin API Routes
Stage 9/10: Private Admin Control Room
Provides comprehensive administrator operations, telemetry, device controls,
user directory, global event monitoring, incident lifecycle, threat intelligence,
model monitoring, and audit logging.
"""
import hmac
import json
import time
from collections import defaultdict
from datetime import datetime, timezone, timedelta
from typing import Optional, List, Dict, Any

from fastapi import APIRouter, Depends, Header, HTTPException, Query, Request, status
from fastapi.responses import StreamingResponse, JSONResponse
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session
from sqlalchemy import desc, asc, func, or_

from app.core.config import settings
from app.core.feature_flags import feature_flags
from app.core.alert_manager import alert_manager
from app.core.observability import metrics_tracker, get_detailed_health_status
from app.core.job_manager import job_manager
from app.core.auth_utils import create_access_token, verify_access_token, verify_password, hash_password
from app.services.model_monitor import model_monitor
from app.services.threat_intel_ops import threat_intel_ops
from app.services.notification_service import notification_service
from app.services.email_service import email_service
from app.database.session import get_db

from app.models.user import User
from app.models.device import Device
from app.models.security_event import SecurityEvent
from app.models.incident import SecurityIncident, IncidentAction
from app.models.threat_intel import ThreatIndicator, ThreatFeedLog
from app.models.feedback import AnalysisFeedback
from app.models.admin_audit import AdminAuditLog
from app.models.phone_reputation import PhoneReputation
from app.models.sms_analysis import SmsAnalysis
from app.models.complaint import CybercrimeComplaint
from app.models.notification import Notification
from app.models.apk_release import ApkRelease
from app.models.community_report import CommunityReport
from app.models.analysis_history import AnalysisHistory
from app.models.system_config import SystemConfig
from app.schemas.notification import NotificationCreate

router = APIRouter(tags=["Private Admin SOC Operations"])


# ---------------------------------------------------------------------------
# Strict Administrator Authentication Dependency
# ---------------------------------------------------------------------------

class AdminAuthContext:
    def __init__(self, admin_id: str, auth_method: str):
        self.admin_id = admin_id
        self.auth_method = auth_method  # "TOKEN" or "KEY"


def require_admin_access(
    request: Request,
    x_admin_key: Optional[str] = Header(None, alias="x-admin-key"),
    db: Session = Depends(get_db)
) -> AdminAuthContext:
    """
    Enforces strict administrator authentication.
    Accepts:
    1. X-Admin-Key header validated via constant-time comparison (Master Secret Key).
    2. X-Admin-Key header containing a verified Admin JWT token.
    3. Authorization: Bearer <token> where token is a verified Admin JWT.
    Fails closed with HTTP 401 Unauthorized if missing, forged, or invalid.
    """
    # 1. Check X-Admin-Key header
    if x_admin_key:
        clean_key = x_admin_key.strip()
        if settings.ADMIN_SECRET_KEY and hmac.compare_digest(clean_key, settings.ADMIN_SECRET_KEY):
            return AdminAuthContext(admin_id="master_admin", auth_method="KEY")
        # Check if X-Admin-Key is a valid Admin JWT token
        token_payload = verify_access_token(clean_key)
        if token_payload and token_payload.get("role") in ("admin", "superadmin"):
            return AdminAuthContext(
                admin_id=str(token_payload.get("username") or token_payload.get("sub") or "admin"),
                auth_method="TOKEN"
            )

    # 2. Check Authorization Bearer JWT Token
    auth_header = request.headers.get("Authorization")
    if auth_header and auth_header.startswith("Bearer "):
        token = auth_header[7:].strip()
        payload = verify_access_token(token)
        if payload and payload.get("role") in ("admin", "superadmin"):
            return AdminAuthContext(
                admin_id=str(payload.get("username") or payload.get("sub") or "admin"),
                auth_method="TOKEN"
            )

    raise HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Unauthorized: Administrator authentication required. Provide valid X-Admin-Key or Admin Bearer Token."
    )


# ---------------------------------------------------------------------------
# Request / Response Schemas
# ---------------------------------------------------------------------------

class AdminLoginRequest(BaseModel):
    admin_key: Optional[str] = None
    username: Optional[str] = None
    password: Optional[str] = None


class FeatureFlagUpdate(BaseModel):
    enabled: bool


class UserStatusUpdate(BaseModel):
    is_active: bool


class IncidentCreateRequest(BaseModel):
    category: str = Field(..., max_length=100)
    title: str = Field(..., max_length=255)
    severity: str = Field("HIGH", max_length=50)
    summary: str
    target_or_indicator: Optional[str] = None
    device_id: Optional[str] = None


class IncidentUpdateRequest(BaseModel):
    status: Optional[str] = Field(None, max_length=50)
    resolution_notes: Optional[str] = None
    user_acknowledged: Optional[bool] = None


class ThreatIndicatorCreate(BaseModel):
    indicator_type: str = Field(..., max_length=50)  # URL, DOMAIN, IP, PHONE, HASH
    indicator_value: str = Field(..., max_length=255)
    threat_type: str = Field("MALICIOUS", max_length=100)
    source_name: str = Field("ADMIN_MANUAL", max_length=100)
    confidence: float = Field(0.95, ge=0.0, le=1.0)


class ReviewUpdateRequest(BaseModel):
    review_status: str = Field(..., description="UNDER_REVIEW | CONFIRMED | REJECTED | INCONCLUSIVE")
    reviewer_notes: Optional[str] = Field(None, max_length=2000)
    reviewed_by: Optional[str] = Field(None, max_length=100)
    model_config = {"str_strip_whitespace": True}


class AdminPasswordChangeRequest(BaseModel):
    current_password: str = Field(..., min_length=1)
    new_password: str = Field(..., min_length=8, max_length=128)


class AdminComplaintUpdateRequest(BaseModel):
    status: Optional[str] = Field(None, max_length=50)
    assigned_admin: Optional[str] = Field(None, max_length=100)
    official_notes: Optional[str] = None
    resolution_details: Optional[str] = None


class AdminNotificationSendRequest(BaseModel):
    title: str = Field(..., min_length=2, max_length=200)
    message: str = Field(..., min_length=2, max_length=2000)
    severity: str = Field("INFO", max_length=32)  # INFO, LOW, MEDIUM, HIGH, CRITICAL
    category: str = Field("SYSTEM_ALERT", max_length=64)  # ANNOUNCEMENT, SECURITY_ALERT, APP_UPDATE, SYSTEM_ALERT
    target_device_id: Optional[str] = None
    recommended_action: Optional[str] = None


class ApkReleaseCreateRequest(BaseModel):
    version_name: str = Field(..., min_length=1, max_length=32)
    version_code: int = Field(..., ge=1)
    release_notes: str = Field(..., min_length=2)
    download_url: str = Field(..., min_length=5, max_length=512)
    sha256_checksum: Optional[str] = Field(None, max_length=128)
    file_size_mb: Optional[float] = Field(None, ge=0.0)
    status: str = Field("ACTIVE", max_length=32)
    is_mandatory_update: bool = False


class ApkReleaseUpdateRequest(BaseModel):
    status: Optional[str] = Field(None, max_length=32)
    release_notes: Optional[str] = None
    download_url: Optional[str] = Field(None, max_length=512)
    is_mandatory_update: Optional[bool] = None


class AdminSettingsUpdateRequest(BaseModel):
    settings: Dict[str, str]


# In-memory login failure rate limiter: ip -> list of timestamps
_admin_login_failures: Dict[str, List[float]] = defaultdict(list)
ADMIN_LOGIN_WINDOW_SEC = 300
MAX_ADMIN_LOGIN_FAILURES = 10


# ---------------------------------------------------------------------------
# Section 0: Administrator Authentication Routes
# ---------------------------------------------------------------------------

@router.post(
    "/admin/auth/login",
    status_code=status.HTTP_200_OK,
    summary="Admin Control Room Authentication",
    description="Authenticates platform administrator using master key or admin credentials. Returns short-lived session token."
)
def admin_login(
    payload: AdminLoginRequest,
    request: Request,
    db: Session = Depends(get_db)
):
    ip = request.client.host if request.client else "unknown"
    now_ts = time.time()
    _admin_login_failures[ip] = [t for t in _admin_login_failures[ip] if now_ts - t < ADMIN_LOGIN_WINDOW_SEC]
    if len(_admin_login_failures[ip]) >= MAX_ADMIN_LOGIN_FAILURES:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Too many failed login attempts. Please wait 5 minutes before trying again."
        )

    # Authenticate via master key
    if payload.admin_key and settings.ADMIN_SECRET_KEY:
        if hmac.compare_digest(payload.admin_key.strip(), settings.ADMIN_SECRET_KEY):
            _admin_login_failures[ip].clear()
            token = create_access_token(
                {"sub": "master_admin", "username": "admin", "role": "admin", "is_admin": True},
                expires_minutes=240
            )
            # Record audit log
            db.add(AdminAuditLog(
                admin_identifier="master_admin",
                action="ADMIN_LOGIN_SUCCESS",
                target_type="SYSTEM",
                details=json.dumps({"method": "KEY", "ip": ip}),
                ip_address=ip
            ))
            db.commit()
            return {
                "access_token": token,
                "token_type": "bearer",
                "role": "admin",
                "expires_in_seconds": 14400,
                "message": "Administrator authenticated successfully."
            }

    # Authenticate via database admin username + password
    if payload.username and payload.password:
        user = db.query(User).filter(
            User.username == payload.username.strip(),
            User.role.in_(["admin", "superadmin"]),
            User.is_active == True
        ).first()
        if user and verify_password(payload.password, user.hashed_password):
            _admin_login_failures[ip].clear()
            user.last_login = datetime.now(timezone.utc)
            token = create_access_token(
                {"sub": str(user.id), "username": user.username, "role": user.role, "is_admin": True},
                expires_minutes=240
            )
            db.add(AdminAuditLog(
                admin_identifier=user.username,
                action="ADMIN_LOGIN_SUCCESS",
                target_type="USER",
                target_id=str(user.id),
                details=json.dumps({"method": "CREDENTIALS", "ip": ip}),
                ip_address=ip
            ))
            db.commit()
            return {
                "access_token": token,
                "token_type": "bearer",
                "role": user.role,
                "expires_in_seconds": 14400,
                "message": "Administrator authenticated successfully."
            }

    # Record failed login attempt in rate limiter and audit log
    _admin_login_failures[ip].append(now_ts)
    try:
        db.add(AdminAuditLog(
            admin_identifier=payload.username.strip() if payload.username else "unknown",
            action="ADMIN_LOGIN_FAILED",
            target_type="SYSTEM",
            details=json.dumps({"ip": ip, "method": "KEY" if payload.admin_key else "CREDENTIALS"}),
            ip_address=ip
        ))
        db.commit()
    except Exception:
        db.rollback()

    raise HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Invalid administrator credentials or secret key."
    )


@router.post(
    "/admin/auth/logout",
    status_code=status.HTTP_200_OK,
    summary="Admin Logout",
    description="Records administrator session termination in audit log."
)
def admin_logout(
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    ip = request.client.host if request.client else "unknown"
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="ADMIN_LOGOUT",
        target_type="SYSTEM",
        details=json.dumps({"method": auth.auth_method, "ip": ip}),
        ip_address=ip
    ))
    db.commit()
    return {"status": "LOGGED_OUT", "message": "Administrator session terminated."}


@router.post(
    "/admin/auth/change-password",
    status_code=status.HTTP_200_OK,
    summary="Change Admin Password",
    description="Updates password for the authenticated administrator account."
)
def admin_change_password(
    payload: AdminPasswordChangeRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    user = db.query(User).filter(
        User.username == auth.admin_id,
        User.role.in_(["admin", "superadmin"])
    ).first()
    if not user:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Password change is only supported when logged in with database SOC Operator Credentials."
        )
    if not verify_password(payload.current_password, user.hashed_password):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Current password is incorrect."
        )

    user.hashed_password = hash_password(payload.new_password)
    user.updated_at = datetime.now(timezone.utc)
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="ADMIN_PASSWORD_CHANGED",
        target_type="USER",
        target_id=str(user.id),
        details=json.dumps({"username": user.username}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()
    return {"status": "UPDATED", "message": "Administrator password updated successfully."}


@router.get(
    "/admin/auth/verify",
    status_code=status.HTTP_200_OK,
    summary="Verify Admin Session",
    description="Validates current administrator session status."
)
def admin_verify(auth: AdminAuthContext = Depends(require_admin_access)):
    return {
        "status": "AUTHENTICATED",
        "admin_id": auth.admin_id,
        "auth_method": auth.auth_method,
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


# ---------------------------------------------------------------------------
# Section A: Live System Overview
# ---------------------------------------------------------------------------

@router.get(
    "/admin/overview",
    status_code=status.HTTP_200_OK,
    summary="Admin System Overview",
    description="Complete real-time platform overview queried directly from backend database."
)
def admin_overview(
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    now = datetime.now(timezone.utc)
    today_start = datetime(now.year, now.month, now.day, tzinfo=timezone.utc)

    # 1. User Statistics
    total_users = db.query(User).count()
    active_users = db.query(User).filter(User.is_active == True).count()

    # 2. Device Statistics
    total_devices = db.query(Device).count()
    active_cutoff = now - timedelta(hours=24)
    active_devices = db.query(Device).filter(Device.last_seen_at >= active_cutoff, Device.is_revoked == False).count()
    inactive_devices = db.query(Device).filter(Device.last_seen_at < active_cutoff, Device.is_revoked == False).count()
    revoked_devices = db.query(Device).filter(Device.is_revoked == True).count()

    # 3. Security Event Statistics
    total_events = db.query(SecurityEvent).count()
    events_today = db.query(SecurityEvent).filter(SecurityEvent.created_at >= today_start).count()
    critical_events = db.query(SecurityEvent).filter(SecurityEvent.severity == "CRITICAL").count()
    high_events = db.query(SecurityEvent).filter(SecurityEvent.severity == "HIGH").count()

    events_by_component = dict(
        db.query(SecurityEvent.source_component, func.count(SecurityEvent.id))
        .group_by(SecurityEvent.source_component)
        .all()
    )

    # 4. Incident Statistics
    total_incidents = db.query(SecurityIncident).count()
    active_incidents = db.query(SecurityIncident).filter(
        SecurityIncident.status.notin_(["RESOLVED", "CLOSED", "FALSE_POSITIVE"])
    ).count()
    critical_incidents = db.query(SecurityIncident).filter(
        SecurityIncident.severity == "CRITICAL",
        SecurityIncident.status.notin_(["RESOLVED", "CLOSED", "FALSE_POSITIVE"])
    ).count()
    pending_investigations = db.query(SecurityIncident).filter(
        SecurityIncident.status.in_(["NEW", "INVESTIGATING", "ACTION_REQUIRED"])
    ).count()
    resolved_incidents = db.query(SecurityIncident).filter(
        SecurityIncident.status.in_(["RESOLVED", "CLOSED"])
    ).count()

    # 5. Threat Intelligence
    total_threat_indicators = db.query(ThreatIndicator).count()
    active_threat_indicators = db.query(ThreatIndicator).filter(ThreatIndicator.is_active == True).count()
    total_phone_reputations = db.query(PhoneReputation).count()
    last_feed = db.query(ThreatFeedLog).order_by(desc(ThreatFeedLog.fetched_at)).first()

    # 5b. Complaints & Scams Prevented (strictly DB-backed)
    total_complaints = db.query(CybercrimeComplaint).count()
    new_complaints = db.query(CybercrimeComplaint).filter(
        CybercrimeComplaint.status.in_(["NEW", "DRAFT", "OFFICIALLY_SUBMITTED"])
    ).count()
    threats_detected_count = db.query(SecurityEvent).filter(
        SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])
    ).count()
    scams_prevented_count = db.query(SecurityEvent).filter(
        or_(
            SecurityEvent.is_resolved == True,
            SecurityEvent.event_type.in_(["BROWSER_BLOCKED_URL", "SCAM_BLOCKED"])
        )
    ).count()

    # 5c. User Growth (last 14 days daily, weekly, monthly)
    daily_growth = []
    for days_ago in range(13, -1, -1):
        day_start = (now - timedelta(days=days_ago)).replace(hour=0, minute=0, second=0, microsecond=0)
        day_end = day_start + timedelta(days=1)
        reg_count = db.query(User).filter(User.created_at >= day_start, User.created_at < day_end).count()
        cum_count = db.query(User).filter(User.created_at < day_end).count()
        daily_growth.append({
            "date": day_start.strftime("%Y-%m-%d"),
            "label": day_start.strftime("%d %b"),
            "registrations": reg_count,
            "total_users": cum_count
        })

    weekly_registrations = db.query(User).filter(User.created_at >= now - timedelta(days=7)).count()
    monthly_registrations = db.query(User).filter(User.created_at >= now - timedelta(days=30)).count()

    # 5d. Recent Activity Feed (aggregated from real DB tables)
    recent_activity = []
    for u in db.query(User).order_by(desc(User.created_at)).limit(5).all():
        recent_activity.append({
            "type": "USER_REGISTERED",
            "title": f"User registered: {u.username}",
            "detail": f"Role: {u.role} | Consent: {'Yes' if u.consent_given else 'No'}",
            "timestamp": u.created_at.isoformat()
        })
    for d in db.query(Device).order_by(desc(Device.registered_at)).limit(5).all():
        recent_activity.append({
            "type": "DEVICE_REGISTERED",
            "title": f"Device enrolled: {d.device_name}",
            "detail": f"ID: {d.device_id[:12]}... | v{d.app_version}",
            "timestamp": d.registered_at.isoformat()
        })
    for ev in db.query(SecurityEvent).filter(SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])).order_by(desc(SecurityEvent.created_at)).limit(5).all():
        recent_activity.append({
            "type": "THREAT_DETECTED",
            "title": f"[{ev.severity}] {ev.event_type}",
            "detail": ev.description[:120],
            "timestamp": ev.created_at.isoformat()
        })
    for cmp_item in db.query(CybercrimeComplaint).order_by(desc(CybercrimeComplaint.created_at)).limit(5).all():
        recent_activity.append({
            "type": "COMPLAINT_RECEIVED",
            "title": f"Complaint {cmp_item.complaint_id}",
            "detail": f"{cmp_item.complaint_category} | Status: {cmp_item.status}",
            "timestamp": cmp_item.created_at.isoformat()
        })
    for lg in db.query(AdminAuditLog).order_by(desc(AdminAuditLog.created_at)).limit(5).all():
        recent_activity.append({
            "type": "ADMIN_ACTION",
            "title": f"Admin {lg.action}",
            "detail": f"By {lg.admin_identifier}" + (f" on {lg.target_id}" if lg.target_id else ""),
            "timestamp": lg.created_at.isoformat()
        })
    recent_activity.sort(key=lambda x: x["timestamp"], reverse=True)
    recent_activity = recent_activity[:15]

    # 6. Observability & Subsystem Health
    health = get_detailed_health_status()
    metrics = metrics_tracker.get_metrics_summary()
    alerts_summary = alert_manager.get_summary()

    return {
        "platform": settings.APP_NAME,
        "version": settings.APP_VERSION,
        "environment": settings.APP_ENV,
        "timestamp": now.isoformat(),
        "health_status": health["status"],
        "overall_health": health["status"],
        "subsystems": health["services"],
        "users": {
            "total": total_users,
            "active": active_users,
            "weekly_registrations": weekly_registrations,
            "monthly_registrations": monthly_registrations,
            "growth_series": daily_growth
        },
        "devices": {
            "total_registered": total_devices,
            "active": active_devices,
            "inactive": inactive_devices,
            "revoked": revoked_devices
        },
        "events": {
            "total": total_events,
            "today": events_today,
            "threats_detected": threats_detected_count,
            "scams_prevented": scams_prevented_count,
            "critical": critical_events,
            "high": high_events,
            "by_component": events_by_component
        },
        "complaints": {
            "total": total_complaints,
            "open": new_complaints
        },
        "incidents": {
            "total": total_incidents,
            "active": active_incidents,
            "critical": critical_incidents,
            "pending_investigation": pending_investigations,
            "resolved": resolved_incidents
        },
        "threat_intelligence": {
            "total_indicators": total_threat_indicators,
            "active_indicators": active_threat_indicators,
            "phone_reputation_entries": total_phone_reputations,
            "last_sync": last_feed.fetched_at.isoformat() if last_feed else None
        },
        "performance": {
            "total_requests": metrics["total_requests"],
            "error_rate_percent": metrics["error_rate_percent"],
            "uptime_seconds": metrics["uptime_seconds"]
        },
        "alerts": alerts_summary,
        "recent_activity": recent_activity,
        "ai_models": model_monitor.get_models_overview(),
        "feature_flags": feature_flags.get_all_flags()
    }


# ---------------------------------------------------------------------------
# Section B: User Directory
# ---------------------------------------------------------------------------

@router.get(
    "/admin/users",
    status_code=status.HTTP_200_OK,
    summary="Admin User Directory",
    description="Lists registered platform accounts with search, role filter, pagination, and privacy masking."
)
def admin_list_users(
    search: Optional[str] = Query(None, description="Search by name, username, email or mobile"),
    role: Optional[str] = Query(None, description="Filter by role: citizen, analyst, admin"),
    is_active: Optional[bool] = Query(None),
    date_from: Optional[str] = Query(None, description="ISO date filter YYYY-MM-DD"),
    date_to: Optional[str] = Query(None, description="ISO date filter YYYY-MM-DD"),
    sort_by: str = Query("created_at", description="created_at | last_login | username"),
    sort_order: str = Query("desc", description="asc | desc"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(User)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            User.username.ilike(s),
            User.email.ilike(s),
            User.full_name.ilike(s),
            User.mobile_number.ilike(s)
        ))
    if role:
        query = query.filter(User.role == role.lower())
    if is_active is not None:
        query = query.filter(User.is_active == is_active)
    if date_from:
        try:
            dt_from = datetime.fromisoformat(date_from.replace("Z", "+00:00"))
            query = query.filter(User.created_at >= dt_from)
        except ValueError:
            pass
    if date_to:
        try:
            dt_to = datetime.fromisoformat(date_to.replace("Z", "+00:00"))
            if len(date_to) <= 10:
                dt_to = dt_to + timedelta(days=1)
            query = query.filter(User.created_at < dt_to)
        except ValueError:
            pass

    sort_col = {
        "username": User.username,
        "last_login": User.last_login,
        "created_at": User.created_at
    }.get(sort_by, User.created_at)
    order_expr = asc(sort_col) if sort_order.lower() == "asc" else desc(sort_col)

    total = query.count()
    offset = (page - 1) * limit
    users = query.order_by(order_expr).offset(offset).limit(limit).all()

    items = []
    for u in users:
        # Mask sensitive PII in directory list
        email_parts = u.email.split("@")
        masked_email = f"{email_parts[0][:2]}***@{email_parts[1]}" if len(email_parts) == 2 else u.email
        masked_mobile = f"{u.mobile_number[:4]}****{u.mobile_number[-2:]}" if u.mobile_number and len(u.mobile_number) >= 8 else u.mobile_number

        user_devices = db.query(Device).filter(Device.user_id == u.id).all()
        device_ids = [d.device_id for d in user_devices]
        threat_count = 0
        if device_ids:
            threat_count = db.query(SecurityEvent).filter(
                SecurityEvent.device_id.in_(device_ids),
                SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])
            ).count()

        items.append({
            "id": u.id,
            "full_name": u.full_name,
            "username": u.username,
            "email_masked": masked_email,
            "mobile_masked": masked_mobile,
            "role": u.role,
            "is_active": u.is_active,
            "is_email_verified": u.is_email_verified,
            "is_mobile_verified": u.is_mobile_verified,
            "consent_given": u.consent_given,
            "device_count": len(user_devices),
            "threat_count": threat_count,
            "last_login": u.last_login.isoformat() if u.last_login else None,
            "created_at": u.created_at.isoformat(),
            "updated_at": u.updated_at.isoformat()
        })

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "users": items
    }


@router.get(
    "/admin/users/{user_id}",
    status_code=status.HTTP_200_OK,
    summary="Admin Detailed User Inspection",
    description="Returns full authorized user profile (excluding secrets/hashes/OTPs), registered devices, security events, and complaints. Audited."
)
def admin_get_user_detail(
    user_id: int,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"User ID {user_id} not found.")

    devices = db.query(Device).filter(Device.user_id == user.id).order_by(desc(Device.last_seen_at)).all()
    device_ids = [d.device_id for d in devices]

    events = []
    if device_ids:
        events = (
            db.query(SecurityEvent)
            .filter(SecurityEvent.device_id.in_(device_ids))
            .order_by(desc(SecurityEvent.created_at))
            .limit(30)
            .all()
        )

    complaints = (
        db.query(CybercrimeComplaint)
        .filter(CybercrimeComplaint.user_id == user.id)
        .order_by(desc(CybercrimeComplaint.created_at))
        .limit(20)
        .all()
    )

    # Audit sensitive user detail access
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="ADMIN_VIEW_USER_DETAIL",
        target_type="USER",
        target_id=str(user.id),
        details=json.dumps({"username": user.username}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "user": {
            "id": user.id,
            "full_name": user.full_name,
            "username": user.username,
            "email": user.email,
            "mobile_number": user.mobile_number,
            "role": user.role,
            "is_active": user.is_active,
            "is_email_verified": user.is_email_verified,
            "is_mobile_verified": user.is_mobile_verified,
            "consent_given": user.consent_given,
            "consent_timestamp": user.consent_timestamp.isoformat() if user.consent_timestamp else None,
            "last_login": user.last_login.isoformat() if user.last_login else None,
            "created_at": user.created_at.isoformat(),
            "updated_at": user.updated_at.isoformat(),
        },
        "devices": [
            {
                "device_id": d.device_id,
                "device_name": d.device_name,
                "manufacturer": d.manufacturer,
                "android_version": d.android_version,
                "app_version": d.app_version,
                "status": d.status,
                "security_posture": d.security_posture,
                "registered_at": d.registered_at.isoformat(),
                "last_seen_at": d.last_seen_at.isoformat()
            }
            for d in devices
        ],
        "security_events": [
            {
                "event_id": ev.event_id,
                "event_type": ev.event_type,
                "severity": ev.severity,
                "source_component": ev.source_component,
                "device_id": ev.device_id,
                "threat_indicator": ev.threat_indicator,
                "risk_score": ev.risk_score,
                "description": ev.description,
                "created_at": ev.created_at.isoformat()
            }
            for ev in events
        ],
        "complaints": [
            {
                "complaint_id": c.complaint_id,
                "complaint_category": c.complaint_category,
                "status": c.status,
                "financial_loss_inr": c.financial_loss_inr,
                "created_at": c.created_at.isoformat()
            }
            for c in complaints
        ]
    }


@router.patch(
    "/admin/users/{user_id}/status",
    status_code=status.HTTP_200_OK,
    summary="Update User Account Status",
    description="Activates or deactivates a user account. Records administrative audit log."
)
def admin_update_user_status(
    user_id: int,
    payload: UserStatusUpdate,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"User ID {user_id} not found.")

    user.is_active = payload.is_active
    user.updated_at = datetime.now(timezone.utc)

    # Record Audit Log
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="USER_STATUS_UPDATED",
        target_type="USER",
        target_id=str(user.id),
        details=json.dumps({"is_active": payload.is_active, "username": user.username}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "user_id": user.id,
        "username": user.username,
        "is_active": user.is_active,
        "message": f"User account has been {'activated' if user.is_active else 'deactivated'}."
    }


# ---------------------------------------------------------------------------
# Section C: Device Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/devices",
    status_code=status.HTTP_200_OK,
    summary="Admin Device Management Directory",
    description="Lists registered mobile and client devices with posture, version, and threat event metrics."
)
def admin_list_devices(
    search: Optional[str] = Query(None, description="Search by device_id, device_name, or manufacturer"),
    status_filter: Optional[str] = Query(None, alias="status"),
    user_id: Optional[int] = Query(None, description="Filter by associated user ID"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(Device)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            Device.device_id.ilike(s),
            Device.device_name.ilike(s),
            Device.manufacturer.ilike(s)
        ))
    if status_filter:
        query = query.filter(Device.status == status_filter.upper())
    if user_id is not None:
        query = query.filter(Device.user_id == user_id)

    total = query.count()
    offset = (page - 1) * limit
    devices = query.order_by(desc(Device.last_seen_at)).offset(offset).limit(limit).all()

    items = []
    for d in devices:
        event_count = db.query(SecurityEvent).filter(SecurityEvent.device_id == d.device_id).count()
        last_ev = (
            db.query(SecurityEvent)
            .filter(SecurityEvent.device_id == d.device_id)
            .order_by(desc(SecurityEvent.created_at))
            .first()
        )
        owner = db.query(User).filter(User.id == d.user_id).first() if d.user_id else None
        items.append({
            "id": d.id,
            "device_id": d.device_id,
            "user_id": d.user_id,
            "username": owner.username if owner else None,
            "full_name": owner.full_name if owner else None,
            "device_name": d.device_name,
            "manufacturer": d.manufacturer,
            "android_version": d.android_version,
            "app_version": d.app_version,
            "status": d.status,
            "security_posture": d.security_posture,
            "is_revoked": d.is_revoked,
            "registered_at": d.registered_at.isoformat(),
            "last_seen_at": d.last_seen_at.isoformat(),
            "event_count": event_count,
            "last_event_type": last_ev.event_type if last_ev else None,
            "last_event_time": last_ev.created_at.isoformat() if last_ev else None
        })

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "devices": items
    }


@router.post(
    "/admin/devices/{device_id}/activate",
    status_code=status.HTTP_200_OK,
    summary="Activate Device Access (Admin)",
    description="Reactivates a suspended or inactive device. Audited."
)
def admin_activate_device(
    device_id: str,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    device = db.query(Device).filter(Device.device_id == device_id).first()
    if not device:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Device '{device_id}' not found.")

    device.status = "ACTIVE"
    device.is_revoked = False
    device.security_posture = "PROTECTED"

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="DEVICE_ACTIVATED",
        target_type="DEVICE",
        target_id=device_id,
        details=json.dumps({"device_name": device.device_name}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "device_id": device_id,
        "status": "ACTIVE",
        "message": f"Device '{device_id}' has been activated."
    }


@router.post(
    "/admin/devices/{device_id}/revoke",
    status_code=status.HTTP_200_OK,
    summary="Revoke Device Credentials (Admin)",
    description="Revokes device authentication and blocks access. Audited."
)
def admin_revoke_device(
    device_id: str,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    device = db.query(Device).filter(Device.device_id == device_id).first()
    if not device:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Device '{device_id}' not found.")

    device.status = "REVOKED"
    device.is_revoked = True
    device.device_token_hash = None
    device.security_posture = "REVOKED"

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="DEVICE_REVOKED",
        target_type="DEVICE",
        target_id=device_id,
        details=json.dumps({"device_name": device.device_name}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "device_id": device_id,
        "status": "REVOKED",
        "message": f"Device '{device_id}' credentials revoked successfully."
    }


@router.post(
    "/admin/devices/{device_id}/suspend",
    status_code=status.HTTP_200_OK,
    summary="Suspend Device Access (Admin)",
    description="Temporarily suspends device synchronization. Audited."
)
def admin_suspend_device(
    device_id: str,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    device = db.query(Device).filter(Device.device_id == device_id).first()
    if not device:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Device '{device_id}' not found.")

    device.status = "SUSPENDED"
    device.security_posture = "AT_RISK"

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="DEVICE_SUSPENDED",
        target_type="DEVICE",
        target_id=device_id,
        details=json.dumps({"device_name": device.device_name}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "device_id": device_id,
        "status": "SUSPENDED",
        "message": f"Device '{device_id}' has been suspended."
    }


@router.get(
    "/admin/devices/{device_id}/activity",
    status_code=status.HTTP_200_OK,
    summary="Admin Device Activity Inspection",
    description="Returns security events and telemetry for a specific device."
)
def admin_get_device_activity(
    device_id: str,
    limit: int = Query(50, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    device = db.query(Device).filter(Device.device_id == device_id).first()
    if not device:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Device '{device_id}' not found.")

    events = (
        db.query(SecurityEvent)
        .filter(SecurityEvent.device_id == device_id)
        .order_by(desc(SecurityEvent.created_at))
        .limit(limit)
        .all()
    )

    return {
        "device_id": device_id,
        "device_name": device.device_name,
        "total_events": len(events),
        "events": [
            {
                "id": ev.id,
                "event_id": ev.event_id,
                "event_type": ev.event_type,
                "severity": ev.severity,
                "source_component": ev.source_component,
                "threat_indicator": ev.threat_indicator,
                "risk_score": ev.risk_score,
                "detection_reason": ev.detection_reason,
                "description": ev.description,
                "created_at": ev.created_at.isoformat()
            }
            for ev in events
        ]
    }


# ---------------------------------------------------------------------------
# Section D: Global Security Event Monitor
# ---------------------------------------------------------------------------

@router.get(
    "/admin/security-events",
    status_code=status.HTTP_200_OK,
    summary="Global Security Event Monitor",
    description="Cross-platform unified security event feed with comprehensive search, multi-factor filters, and pagination."
)
def admin_list_security_events(
    search: Optional[str] = Query(None, description="Search indicator or description"),
    severity: Optional[str] = Query(None, description="INFO, LOW, MEDIUM, HIGH, CRITICAL"),
    source_component: Optional[str] = Query(None, description="ANDROID_APP, BROWSER_EXTENSION, CENTRAL_RISK_ENGINE"),
    device_id: Optional[str] = Query(None),
    page: int = Query(1, ge=1),
    limit: int = Query(50, ge=1, le=200),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(SecurityEvent)

    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            SecurityEvent.threat_indicator.ilike(s),
            SecurityEvent.description.ilike(s),
            SecurityEvent.detection_reason.ilike(s)
        ))
    if severity:
        query = query.filter(SecurityEvent.severity == severity.upper())
    if source_component:
        query = query.filter(SecurityEvent.source_component == source_component.upper())
    if device_id:
        query = query.filter(SecurityEvent.device_id == device_id)

    total = query.count()
    offset = (page - 1) * limit
    events = query.order_by(desc(SecurityEvent.created_at)).offset(offset).limit(limit).all()

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "events": [
            {
                "id": e.id,
                "event_id": e.event_id,
                "event_type": e.event_type,
                "severity": e.severity,
                "source_component": e.source_component,
                "device_id": e.device_id,
                "threat_indicator": e.threat_indicator,
                "risk_score": e.risk_score,
                "detection_reason": e.detection_reason,
                "description": e.description,
                "verification_status": e.verification_status,
                "processing_status": e.processing_status,
                "incident_id": e.incident_id,
                "is_resolved": e.is_resolved,
                "created_at": e.created_at.isoformat()
            }
            for e in events
        ]
    }


@router.get(
    "/admin/security-events/{event_id}",
    status_code=status.HTTP_200_OK,
    summary="Get Detailed Security Event",
    description="Retrieves full telemetry, raw payload, and incident linkage for a single event."
)
def admin_get_security_event_detail(
    event_id: str,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    event = db.query(SecurityEvent).filter(
        or_(SecurityEvent.event_id == event_id, SecurityEvent.id == int(event_id) if event_id.isdigit() else False)
    ).first()

    if not event:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Security event '{event_id}' not found.")

    return {
        "id": event.id,
        "event_id": event.event_id,
        "event_type": event.event_type,
        "severity": event.severity,
        "source_component": event.source_component,
        "device_id": event.device_id,
        "threat_indicator": event.threat_indicator,
        "risk_score": event.risk_score,
        "detection_reason": event.detection_reason,
        "source_ip": event.source_ip,
        "description": event.description,
        "raw_payload": event.raw_payload,
        "verification_status": event.verification_status,
        "processing_status": event.processing_status,
        "incident_id": event.incident_id,
        "is_resolved": event.is_resolved,
        "created_at": event.created_at.isoformat()
    }


# ---------------------------------------------------------------------------
# Section F: Incident Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/incidents",
    status_code=status.HTTP_200_OK,
    summary="Admin Incident Management Directory",
    description="Lists all security incidents with search, status and severity filtering."
)
def admin_list_incidents(
    search: Optional[str] = Query(None),
    severity: Optional[str] = Query(None),
    status_filter: Optional[str] = Query(None, alias="status"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(SecurityIncident)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            SecurityIncident.incident_number.ilike(s),
            SecurityIncident.title.ilike(s),
            SecurityIncident.target_or_indicator.ilike(s)
        ))
    if severity:
        query = query.filter(SecurityIncident.severity == severity.upper())
    if status_filter:
        query = query.filter(SecurityIncident.status == status_filter.upper())

    total = query.count()
    offset = (page - 1) * limit
    incidents = query.order_by(desc(SecurityIncident.created_at)).offset(offset).limit(limit).all()

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "incidents": [
            {
                "id": inc.id,
                "incident_number": inc.incident_number,
                "category": inc.category,
                "title": inc.title,
                "severity": inc.severity,
                "status": inc.status,
                "summary": inc.summary,
                "target_or_indicator": inc.target_or_indicator,
                "device_id": inc.device_id,
                "user_acknowledged": inc.user_acknowledged,
                "is_false_positive": inc.is_false_positive,
                "resolution_notes": inc.resolution_notes,
                "resolved_at": inc.resolved_at.isoformat() if inc.resolved_at else None,
                "created_at": inc.created_at.isoformat(),
                "updated_at": inc.updated_at.isoformat()
            }
            for inc in incidents
        ]
    }


@router.post(
    "/admin/incidents",
    status_code=status.HTTP_201_CREATED,
    summary="Create Security Incident Manually",
    description="Allows administrator to create a tracked security incident."
)
def admin_create_incident(
    payload: IncidentCreateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    now = datetime.now(timezone.utc)
    incident_count = db.query(SecurityIncident).count() + 1
    inc_num = f"CR-INC-{now.year}-{incident_count:04d}"

    incident = SecurityIncident(
        incident_number=inc_num,
        category=payload.category.upper(),
        title=payload.title,
        severity=payload.severity.upper(),
        status="NEW",
        summary=payload.summary,
        target_or_indicator=payload.target_or_indicator,
        device_id=payload.device_id,
        source_components=json.dumps(["ADMIN_SOC"]),
        created_at=now,
        updated_at=now
    )
    db.add(incident)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="INCIDENT_CREATED",
        target_type="INCIDENT",
        target_id=inc_num,
        details=json.dumps({"title": payload.title, "severity": payload.severity}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()
    db.refresh(incident)

    return {
        "id": incident.id,
        "incident_number": incident.incident_number,
        "title": incident.title,
        "status": incident.status,
        "message": "Incident created successfully."
    }


@router.patch(
    "/admin/incidents/{incident_id}",
    status_code=status.HTTP_200_OK,
    summary="Update Incident Status & Resolution",
    description="Updates status, resolution notes, or false positive flag on an incident."
)
def admin_update_incident(
    incident_id: int,
    payload: IncidentUpdateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    incident = db.query(SecurityIncident).filter(SecurityIncident.id == incident_id).first()
    if not incident:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Incident ID {incident_id} not found.")

    now = datetime.now(timezone.utc)
    if payload.status:
        incident.status = payload.status.upper()
        if incident.status in ("RESOLVED", "CLOSED"):
            incident.resolved_at = now
        if incident.status == "FALSE_POSITIVE":
            incident.is_false_positive = True
            incident.resolved_at = now

    if payload.resolution_notes is not None:
        incident.resolution_notes = payload.resolution_notes

    if payload.user_acknowledged is not None:
        incident.user_acknowledged = payload.user_acknowledged
        incident.acknowledged_at = now

    incident.updated_at = now

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="INCIDENT_UPDATED",
        target_type="INCIDENT",
        target_id=incident.incident_number,
        details=json.dumps({"new_status": incident.status, "notes": incident.resolution_notes}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "id": incident.id,
        "incident_number": incident.incident_number,
        "status": incident.status,
        "resolution_notes": incident.resolution_notes,
        "resolved_at": incident.resolved_at.isoformat() if incident.resolved_at else None,
        "message": "Incident updated successfully."
    }


# ---------------------------------------------------------------------------
# Section G: Threat Intelligence Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/threat-intelligence",
    status_code=status.HTTP_200_OK,
    summary="Admin Threat Intelligence Overview",
    description="Returns aggregate IoC statistics, latest verified threats, and feed health."
)
def admin_get_threat_intel(
    page: int = Query(1, ge=1),
    limit: int = Query(50, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    total = db.query(ThreatIndicator).count()
    active_count = db.query(ThreatIndicator).filter(ThreatIndicator.is_active == True).count()
    offset = (page - 1) * limit

    indicators = (
        db.query(ThreatIndicator)
        .order_by(desc(ThreatIndicator.created_at))
        .offset(offset)
        .limit(limit)
        .all()
    )

    feed_report = threat_intel_ops.get_feed_health_report()

    return {
        "total_indicators": total,
        "active_indicators": active_count,
        "feed_health": feed_report,
        "page": page,
        "limit": limit,
        "indicators": [
            {
                "id": ind.id,
                "type": ind.indicator_type,
                "value": ind.indicator_value,
                "threat_type": ind.threat_type,
                "source": ind.source_name,
                "confidence": ind.confidence_score,
                "is_active": ind.is_active,
                "created_at": ind.created_at.isoformat() if ind.created_at else None
            }
            for ind in indicators
        ]
    }


@router.post(
    "/admin/threat-intelligence/indicators",
    status_code=status.HTTP_201_CREATED,
    summary="Add Verified Threat Indicator",
    description="Manually ingests an IoC into the platform's active threat defense repository."
)
def admin_add_threat_indicator(
    payload: ThreatIndicatorCreate,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    now = datetime.now(timezone.utc)
    clean_val = payload.indicator_value.strip().lower()

    existing = db.query(ThreatIndicator).filter(
        ThreatIndicator.indicator_value == clean_val
    ).first()

    if existing:
        existing.is_active = True
        existing.confidence_score = payload.confidence
        existing.threat_type = payload.threat_type.upper()
        existing.source_name = payload.source_name
        existing.last_seen = now
        db.commit()
        return {"id": existing.id, "value": clean_val, "message": "Indicator updated and re-activated."}

    ind = ThreatIndicator(
        indicator_type=payload.indicator_type.upper(),
        indicator_value=clean_val,
        threat_type=payload.threat_type.upper(),
        source_name=payload.source_name,
        confidence_score=payload.confidence,
        is_active=True,
        first_seen=now,
        last_seen=now,
        created_at=now
    )
    db.add(ind)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="IOC_CREATED",
        target_type="IOC",
        target_id=clean_val,
        details=json.dumps({"type": payload.indicator_type, "threat_type": payload.threat_type}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()
    db.refresh(ind)

    return {
        "id": ind.id,
        "value": ind.indicator_value,
        "type": ind.indicator_type,
        "message": "Indicator successfully added to threat intelligence repository."
    }


@router.delete(
    "/admin/threat-intelligence/indicators/{indicator_id}",
    status_code=status.HTTP_200_OK,
    summary="Deactivate Threat Indicator",
    description="Deactivates an indicator so it no longer blocks traffic."
)
def admin_delete_threat_indicator(
    indicator_id: int,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    ind = db.query(ThreatIndicator).filter(ThreatIndicator.id == indicator_id).first()
    if not ind:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Indicator ID {indicator_id} not found.")

    ind.is_active = False

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="IOC_DEACTIVATED",
        target_type="IOC",
        target_id=ind.indicator_value,
        details=json.dumps({"id": indicator_id}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {"indicator_id": indicator_id, "is_active": False, "message": "Indicator deactivated successfully."}


# ---------------------------------------------------------------------------
# Section H: Alert Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/alerts",
    status_code=status.HTTP_200_OK,
    summary="List Operational Alerts",
    description="Returns active operational alerts requiring administrator attention."
)
def admin_list_alerts(
    limit: int = Query(50, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access)
):
    return {
        "summary": alert_manager.get_summary(),
        "alerts": alert_manager.get_all_alerts(limit=limit),
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


@router.post(
    "/admin/alerts/{alert_id}/acknowledge",
    status_code=status.HTTP_200_OK,
    summary="Acknowledge Alert",
    description="Marks a specific operational alert as acknowledged."
)
def admin_acknowledge_alert(
    alert_id: str,
    auth: AdminAuthContext = Depends(require_admin_access)
):
    success = alert_manager.acknowledge_alert(alert_id)
    if not success:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Alert '{alert_id}' not found.")
    return {
        "alert_id": alert_id,
        "acknowledged": True,
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


@router.post(
    "/admin/alerts/clear",
    status_code=status.HTTP_200_OK,
    summary="Acknowledge All Alerts",
    description="Bulk acknowledges all active operational alerts."
)
def admin_clear_all_alerts(auth: AdminAuthContext = Depends(require_admin_access)):
    count = alert_manager.acknowledge_all()
    return {
        "acknowledged_count": count,
        "message": f"{count} operational alert(s) acknowledged.",
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


# ---------------------------------------------------------------------------
# Section I: AI Model Monitoring
# ---------------------------------------------------------------------------

@router.get(
    "/admin/models",
    status_code=status.HTTP_200_OK,
    summary="AI Model Monitoring & Performance Telemetry",
    description="Returns real runtime health, metrics, feature sets, and latency for deployed ML models."
)
def admin_get_models_telemetry(auth: AdminAuthContext = Depends(require_admin_access)):
    models_overview = model_monitor.get_models_overview()

    return {
        "total_deployed_models": models_overview["total_deployed_models"],
        "governance": {
            "retraining_policy": "STRICT_OFFLINE_VALIDATION_ONLY",
            "auto_retraining": False
        },
        "models": models_overview.get("models", []),
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


@router.get(
    "/admin/model-candidates",
    status_code=status.HTTP_200_OK,
    summary="Model Candidates Governance",
    description="Returns pipeline status and governance rules for AI model evaluation."
)
@router.get("/model-candidates", include_in_schema=False)
def admin_get_model_candidates(auth: AdminAuthContext = Depends(require_admin_access)):
    return {
        "pipeline_status": "MANUAL_REVIEW_REQUIRED",
        "governance_statement": "Automatic retraining from user feedback or input drift is strictly prohibited. All candidates must undergo manual review, offline validation, and human sign-off before deployment.",
        "candidates": [],
        "retraining_policy": "OFFLINE_ONLY"
    }


# ---------------------------------------------------------------------------
# Section J: Platform Health & Deep Diagnostics
# ---------------------------------------------------------------------------

@router.get(
    "/admin/health/diagnostics",
    status_code=status.HTTP_200_OK,
    summary="Deep Platform Operational Diagnostics",
    description="Probes database latency, memory metrics, background queues, and system parameters."
)
def admin_health_diagnostics(
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    # 1. Database Ping Latency Check
    start_t = time.perf_counter()
    try:
        db.execute(func.now())
        db_latency_ms = round((time.perf_counter() - start_t) * 1000, 2)
        db_status = "HEALTHY"
    except Exception as e:
        db_latency_ms = round((time.perf_counter() - start_t) * 1000, 2)
        db_status = f"ERROR: {str(e)}"

    detailed_health = get_detailed_health_status()
    metrics = metrics_tracker.get_metrics_summary()

    return {
        "platform_status": detailed_health["status"],
        "database": {
            "status": db_status,
            "latency_ms": db_latency_ms,
            "type": "PostgreSQL" if "postgresql" in settings.normalized_database_url else "SQLite"
        },
        "services": detailed_health["services"],
        "runtime": {
            "uptime_seconds": metrics["uptime_seconds"],
            "total_requests": metrics["total_requests"],
            "error_rate_percent": metrics["error_rate_percent"],
            "p95_latency_ms": metrics["latency_ms"]["p95"]
        },
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


# ---------------------------------------------------------------------------
# Section K: Administrative Audit Logs
# ---------------------------------------------------------------------------

@router.get(
    "/admin/audit-logs",
    status_code=status.HTTP_200_OK,
    summary="Admin Operational Audit Trail",
    description="Returns chronological audit logs of all administrative actions."
)
def admin_get_audit_logs(
    action: Optional[str] = Query(None),
    page: int = Query(1, ge=1),
    limit: int = Query(50, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(AdminAuditLog)
    if action:
        query = query.filter(AdminAuditLog.action == action.upper())

    total = query.count()
    offset = (page - 1) * limit
    logs = query.order_by(desc(AdminAuditLog.created_at)).offset(offset).limit(limit).all()

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "logs": [
            {
                "id": lg.id,
                "admin": lg.admin_identifier,
                "action": lg.action,
                "target_type": lg.target_type,
                "target_id": lg.target_id,
                "details": lg.details,
                "ip_address": lg.ip_address,
                "created_at": lg.created_at.isoformat()
            }
            for lg in logs
        ]
    }


# ---------------------------------------------------------------------------
# Feature Flags & Feedback Human Review Queue (Preserved & Protected)
# ---------------------------------------------------------------------------

@router.get(
    "/admin/feature-flags",
    status_code=status.HTTP_200_OK,
    summary="List All Feature Flags",
)
def list_feature_flags(auth: AdminAuthContext = Depends(require_admin_access)):
    return {
        "feature_flags": feature_flags.get_all_flags(),
        "timestamp": datetime.now(timezone.utc).isoformat()
    }


@router.patch(
    "/admin/feature-flags/{flag_name}",
    status_code=status.HTTP_200_OK,
    summary="Enable or Disable a Feature Flag",
)
def update_feature_flag(
    flag_name: str,
    payload: FeatureFlagUpdate,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    success = feature_flags.set_flag(flag_name, payload.enabled)
    if not success:
        all_flags = list(feature_flags.get_all_flags().keys())
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"'{flag_name}' is not a registered feature flag. Valid: {all_flags}"
        )

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="FEATURE_FLAG_UPDATED",
        target_type="SYSTEM",
        target_id=flag_name,
        details=json.dumps({"enabled": payload.enabled}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "flag_name": flag_name,
        "enabled": payload.enabled,
        "message": f"Feature flag '{flag_name}' has been {'enabled' if payload.enabled else 'disabled'}.",
        "updated_at": datetime.now(timezone.utc).isoformat()
    }


@router.get(
    "/admin/feedback/pending",
    status_code=status.HTTP_200_OK,
    summary="List Pending Feedback for Human Review",
)
def list_pending_feedback(
    limit: int = Query(20, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    records = (
        db.query(AnalysisFeedback)
        .filter(AnalysisFeedback.review_status == "PENDING")
        .order_by(AnalysisFeedback.created_at.asc())
        .limit(limit)
        .all()
    )

    return {
        "pending_count": len(records),
        "feedback": [
            {
                "feedback_id": r.id,
                "analysis_id": r.analysis_id,
                "target_identifier": r.target_identifier,
                "feedback_category": r.feedback_category,
                "user_explanation": r.user_explanation,
                "user_provided_label": r.user_provided_label,
                "review_status": r.review_status,
                "created_at": r.created_at.isoformat() if r.created_at else None,
            }
            for r in records
        ]
    }


@router.patch(
    "/admin/feedback/{feedback_id}/review",
    status_code=status.HTTP_200_OK,
    summary="Submit Human Review Verdict on Feedback",
)
def review_feedback(
    feedback_id: int,
    payload: ReviewUpdateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    valid_statuses = {"UNDER_REVIEW", "CONFIRMED", "REJECTED", "INCONCLUSIVE"}
    new_status = payload.review_status.upper()
    if new_status not in valid_statuses:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=f"'{payload.review_status}' is invalid. Allowed: {sorted(valid_statuses)}"
        )

    record = db.query(AnalysisFeedback).filter(AnalysisFeedback.id == feedback_id).first()
    if not record:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Feedback ID {feedback_id} not found.")

    record.review_status = new_status
    record.reviewer_notes = payload.reviewer_notes
    record.reviewed_by = payload.reviewed_by or auth.admin_id
    record.reviewed_at = datetime.now(timezone.utc)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="FEEDBACK_REVIEWED",
        target_type="FEEDBACK",
        target_id=str(feedback_id),
        details=json.dumps({"status": new_status, "reviewer": record.reviewed_by}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "feedback_id": record.id,
        "new_review_status": record.review_status,
        "reviewed_by": record.reviewed_by,
        "message": "Feedback verdict recorded in audit trail."
    }


# ---------------------------------------------------------------------------
# Section E: Real-Time Admin Event Stream (SSE)
# ---------------------------------------------------------------------------

@router.get(
    "/admin/stream",
    summary="Real-Time Admin SOC Event Stream (SSE)",
    description="Live Server-Sent Events stream delivering real-time security events, alerts, and counter ticks for the Admin SOC."
)
async def admin_event_stream(
    ticket: Optional[str] = Query(None, description="Connection ticket for web EventSource"),
    x_admin_key: Optional[str] = Header(None, alias="x-admin-key"),
    request: Request = None,
    db: Session = Depends(get_db)
):
    # Authenticate via ticket, header, or query
    is_authenticated = False
    if x_admin_key and settings.ADMIN_SECRET_KEY and hmac.compare_digest(x_admin_key.strip(), settings.ADMIN_SECRET_KEY):
        is_authenticated = True
    elif ticket:
        from app.services.ticket_service import ticket_service
        ticket_data = ticket_service.consume_ticket(ticket)
        if ticket_data and ticket_data.is_admin:
            is_authenticated = True
    elif request:
        auth_header = request.headers.get("Authorization")
        if auth_header and auth_header.startswith("Bearer "):
            payload = verify_access_token(auth_header[7:].strip())
            if payload and payload.get("role") in ("admin", "superadmin"):
                is_authenticated = True

    if not is_authenticated:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Administrator authentication required to subscribe to live SOC stream."
        )

    return StreamingResponse(
        notification_service.stream_notifications(
            client_device_id=None,
            is_admin=True
        ),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "Connection": "keep-alive",
            "X-Accel-Buffering": "no"
        }
    )


# ---------------------------------------------------------------------------
# Section L: Protection Module Dashboards (SMS, Call, Browser, WhatsApp)
# ---------------------------------------------------------------------------

def _device_user_map(db: Session, device_ids: List[str]) -> Dict[str, Dict[str, Any]]:
    if not device_ids:
        return {}
    devs = db.query(Device).filter(Device.device_id.in_(list(set(device_ids)))).all()
    user_ids = [d.user_id for d in devs if d.user_id is not None]
    users_by_id = {}
    if user_ids:
        for u in db.query(User).filter(User.id.in_(user_ids)).all():
            users_by_id[u.id] = u.username
    result = {}
    for d in devs:
        result[d.device_id] = {
            "device_name": d.device_name,
            "user_id": d.user_id,
            "username": users_by_id.get(d.user_id) if d.user_id else None
        }
    return result


@router.get(
    "/admin/protection/sms",
    status_code=status.HTTP_200_OK,
    summary="SMS Protection Telemetry Dashboard",
    description="Real-time SMS analysis statistics and recent suspicious SMS detections from database."
)
def admin_protection_sms(
    limit: int = Query(50, ge=1, le=200),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    total_analyzed = db.query(SmsAnalysis).count()
    suspicious_count = db.query(SmsAnalysis).filter(
        SmsAnalysis.risk_level.in_(["LOW", "MEDIUM", "HIGH", "CRITICAL"])
    ).count()
    high_risk = db.query(SmsAnalysis).filter(SmsAnalysis.risk_level.in_(["HIGH", "CRITICAL"])).count()
    medium_risk = db.query(SmsAnalysis).filter(SmsAnalysis.risk_level == "MEDIUM").count()
    low_risk = db.query(SmsAnalysis).filter(SmsAnalysis.risk_level == "LOW").count()

    recent_sms = db.query(SmsAnalysis).order_by(desc(SmsAnalysis.analyzed_at)).limit(limit).all()
    sms_events = (
        db.query(SecurityEvent)
        .filter(or_(
            SecurityEvent.event_type.ilike("%SMS%"),
            SecurityEvent.source_component == "SMS_SHIELD"
        ))
        .order_by(desc(SecurityEvent.created_at))
        .limit(limit)
        .all()
    )

    dev_map = _device_user_map(
        db,
        [s.device_id for s in recent_sms if s.device_id] + [e.device_id for e in sms_events if e.device_id]
    )

    return {
        "stats": {
            "total_analyzed": total_analyzed,
            "suspicious_detected": suspicious_count,
            "high_risk": high_risk,
            "medium_risk": medium_risk,
            "low_risk": low_risk,
            "warnings_generated": suspicious_count,
            "note": "Android detects and warns users on suspicious SMS; messages are not silently collected."
        },
        "recent_analyses": [
            {
                "id": s.id,
                "device_id": s.device_id,
                "device_name": dev_map.get(s.device_id, {}).get("device_name"),
                "username": dev_map.get(s.device_id, {}).get("username"),
                "risk_score": s.risk_score,
                "risk_level": s.risk_level,
                "fraud_category": s.fraud_category,
                "detection_reasons": json.loads(s.detection_reasons) if s.detection_reasons else [],
                "status": "WARNED" if s.risk_level in ("MEDIUM", "HIGH", "CRITICAL") else "ANALYZED",
                "analyzed_at": s.analyzed_at.isoformat()
            }
            for s in recent_sms
        ],
        "recent_events": [
            {
                "event_id": e.event_id,
                "event_type": e.event_type,
                "severity": e.severity,
                "device_id": e.device_id,
                "username": dev_map.get(e.device_id, {}).get("username") if e.device_id else None,
                "risk_score": e.risk_score,
                "detection_reason": e.detection_reason or e.description,
                "status": "RESOLVED" if e.is_resolved else e.processing_status,
                "created_at": e.created_at.isoformat()
            }
            for e in sms_events
        ]
    }


@router.get(
    "/admin/protection/calls",
    status_code=status.HTTP_200_OK,
    summary="Call Protection Telemetry Dashboard",
    description="Real-time call reputation statistics, high-risk call events, and call-related complaints."
)
def admin_protection_calls(
    limit: int = Query(50, ge=1, le=200),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    total_numbers_tracked = db.query(PhoneReputation).count()
    high_risk_numbers = db.query(PhoneReputation).filter(
        PhoneReputation.risk_level.in_(["HIGH", "CRITICAL"])
    ).count()

    call_events = (
        db.query(SecurityEvent)
        .filter(or_(
            SecurityEvent.event_type.ilike("%CALL%"),
            SecurityEvent.source_component == "CALL_SHIELD"
        ))
        .order_by(desc(SecurityEvent.created_at))
        .limit(limit)
        .all()
    )
    call_complaints = (
        db.query(CybercrimeComplaint)
        .filter(or_(
            CybercrimeComplaint.complaint_category.ilike("%CALL%"),
            CybercrimeComplaint.complaint_category.ilike("%IMPERSONATION%"),
            CybercrimeComplaint.complaint_category.ilike("%DIGITAL_ARREST%")
        ))
        .order_by(desc(CybercrimeComplaint.created_at))
        .limit(25)
        .all()
    )
    reputations = (
        db.query(PhoneReputation)
        .order_by(desc(PhoneReputation.last_reported_at))
        .limit(limit)
        .all()
    )

    dev_map = _device_user_map(db, [e.device_id for e in call_events if e.device_id])

    return {
        "stats": {
            "total_numbers_tracked": total_numbers_tracked,
            "high_risk_numbers": high_risk_numbers,
            "call_events_count": len(call_events),
            "call_complaints_count": len(call_complaints),
            "note": "Call screening operates within Android CallScreeningService and user-initiated number checks."
        },
        "recent_events": [
            {
                "event_id": e.event_id,
                "event_type": e.event_type,
                "severity": e.severity,
                "device_id": e.device_id,
                "username": dev_map.get(e.device_id, {}).get("username") if e.device_id else None,
                "threat_indicator": e.threat_indicator,
                "risk_score": e.risk_score,
                "detection_reason": e.detection_reason or e.description,
                "verification_status": e.verification_status,
                "created_at": e.created_at.isoformat()
            }
            for e in call_events
        ],
        "phone_reputations": [
            {
                "id": p.id,
                "phone_number": p.phone_number,
                "risk_level": p.risk_level,
                "fraud_category": p.fraud_category,
                "report_count": p.report_count,
                "confidence_score": p.confidence_score,
                "source": p.source,
                "is_verified_authority": p.is_verified_authority,
                "last_reported_at": p.last_reported_at.isoformat()
            }
            for p in reputations
        ],
        "call_complaints": [
            {
                "complaint_id": c.complaint_id,
                "user_id": c.user_id,
                "device_id": c.device_id,
                "complaint_category": c.complaint_category,
                "suspect_identifier": c.suspect_identifier,
                "status": c.status,
                "created_at": c.created_at.isoformat()
            }
            for c in call_complaints
        ]
    }


@router.get(
    "/admin/protection/browser",
    status_code=status.HTTP_200_OK,
    summary="Website, Browser & Link Protection Telemetry Dashboard",
    description="Total URL scans, malicious URLs, blocked domains, risk distribution, user-reported websites, device protection status, and model telemetry."
)
def admin_protection_browser(
    search: Optional[str] = Query(None, description="Search domain, indicator, or description"),
    severity: Optional[str] = Query(None, description="Filter by severity"),
    limit: int = Query(50, ge=1, le=200),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    base_filter = or_(
        SecurityEvent.event_type.ilike("%URL%"),
        SecurityEvent.event_type.ilike("%PHISHING%"),
        SecurityEvent.event_type.ilike("%BROWSER%"),
        SecurityEvent.event_type.ilike("%DOMAIN%"),
        SecurityEvent.source_component.in_(["BROWSER_EXTENSION", "ANDROID_DNS_VPN"])
    )
    query = db.query(SecurityEvent).filter(base_filter)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            SecurityEvent.threat_indicator.ilike(s),
            SecurityEvent.description.ilike(s),
            SecurityEvent.detection_reason.ilike(s)
        ))
    if severity:
        query = query.filter(SecurityEvent.severity == severity.upper())

    browser_events = query.order_by(desc(SecurityEvent.created_at)).limit(limit).all()

    total_url_analyses = db.query(func.count(AnalysisHistory.id)).filter(
        AnalysisHistory.module_code.in_(["PHISHING", "WEB_LINK_SCAN"])
    ).scalar() or 0
    if total_url_analyses == 0:
        total_url_analyses = db.query(func.count(AnalysisHistory.id)).scalar() or 0

    malicious_urls = db.query(ThreatIndicator).filter(
        ThreatIndicator.indicator_type.in_(["URL", "DOMAIN"]),
        ThreatIndicator.is_active == True
    ).count()
    domains_blocked = db.query(SecurityEvent).filter(
        or_(
            SecurityEvent.event_type == "BROWSER_BLOCKED_URL",
            SecurityEvent.event_type == "MALICIOUS_DOMAIN_BLOCKED"
        )
    ).count()
    phishing_detected = db.query(SecurityEvent).filter(
        base_filter,
        SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])
    ).count()

    # Risk-level distribution from web/URL security events
    sev_rows = (
        db.query(SecurityEvent.severity, func.count(SecurityEvent.id))
        .filter(base_filter)
        .group_by(SecurityEvent.severity)
        .all()
    )
    risk_distribution = {str(k): int(v) for k, v in sev_rows}

    # User-reported malicious websites
    user_reported_iocs = (
        db.query(ThreatIndicator)
        .filter(
            ThreatIndicator.indicator_type.in_(["URL", "DOMAIN"]),
            ThreatIndicator.source_name.in_(["MOBILE_COMMUNITY", "ADMIN_MANUAL"])
        )
        .order_by(desc(ThreatIndicator.created_at))
        .limit(30)
        .all()
    )

    # Device-level web protection status
    devices = db.query(Device).order_by(desc(Device.last_seen_at)).limit(25).all()
    device_web_status = []
    for d in devices:
        mods = {}
        try:
            mods = json.loads(d.protection_modules) if d.protection_modules else {}
        except Exception:
            mods = {}
        device_web_status.append({
            "device_id": d.device_id,
            "device_name": d.device_name,
            "status": d.status,
            "browser_protection": mods.get("browser_protection", "UNKNOWN"),
            "last_seen_at": d.last_seen_at.isoformat()
        })

    models_info = model_monitor.get_models_overview()
    url_model = next((m for m in models_info.get("models", []) if m.get("model_id") == "PHISHING_URL_CLASSIFIER"), {})
    last_feed = db.query(ThreatFeedLog).order_by(desc(ThreatFeedLog.fetched_at)).first()

    dev_map = _device_user_map(db, [e.device_id for e in browser_events if e.device_id])

    return {
        "stats": {
            "total_url_analyses": total_url_analyses,
            "malicious_urls_detected": phishing_detected,
            "active_malicious_domains": malicious_urls,
            "domains_blocked": domains_blocked,
            "blocked_or_warned_urls": domains_blocked + phishing_detected,
            "recent_events_count": len(browser_events),
            "model_version": url_model.get("model_version", "1.0.0"),
            "threat_intel_status": last_feed.status if last_feed else "ONLINE",
            "threat_intel_last_sync": last_feed.fetched_at.isoformat() if last_feed else None,
        },
        "risk_level_distribution": risk_distribution,
        "recent_events": [
            {
                "event_id": e.event_id,
                "event_type": e.event_type,
                "severity": e.severity,
                "source_component": e.source_component,
                "device_id": e.device_id,
                "username": dev_map.get(e.device_id, {}).get("username") if e.device_id else None,
                "threat_indicator": e.threat_indicator,
                "risk_score": e.risk_score,
                "detection_reason": e.detection_reason or e.description,
                "verification_status": e.verification_status,
                "action_taken": "BLOCKED" if "BLOCKED" in (e.event_type or "") else ("WARNED" if e.severity in ("MEDIUM", "HIGH", "CRITICAL") else "SCANNED"),
                "created_at": e.created_at.isoformat()
            }
            for e in browser_events
        ],
        "user_reported_websites": [
            {
                "id": ind.id,
                "indicator_value": ind.indicator_value,
                "threat_type": ind.threat_type,
                "source": ind.source_name,
                "confidence": ind.confidence_score,
                "is_active": ind.is_active,
                "created_at": ind.created_at.isoformat() if ind.created_at else None
            }
            for ind in user_reported_iocs
        ],
        "device_web_status": device_web_status
    }


@router.patch(
    "/admin/protection/browser/events/{event_id}/review",
    status_code=status.HTTP_200_OK,
    summary="Review Browser/URL Security Event",
    description="Marks a web protection security event as CONFIRMED_MALICIOUS or FALSE_POSITIVE. Audited."
)
def admin_review_browser_event(
    event_id: str,
    verification_status: str = Query(..., description="CONFIRMED_MALICIOUS | FALSE_POSITIVE | UNVERIFIED"),
    request: Request = None,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    allowed = {"CONFIRMED_MALICIOUS", "FALSE_POSITIVE", "UNVERIFIED", "CORROBORATED"}
    clean_st = verification_status.upper().strip()
    if clean_st not in allowed:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=f"Invalid verification_status. Allowed: {sorted(allowed)}")

    ev = db.query(SecurityEvent).filter(SecurityEvent.event_id == event_id).first()
    if not ev:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Event '{event_id}' not found.")

    ev.verification_status = clean_st
    if clean_st == "FALSE_POSITIVE":
        ev.is_resolved = True
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="WEB_EVENT_REVIEWED",
        target_type="SECURITY_EVENT",
        target_id=event_id,
        details=json.dumps({"verification_status": clean_st, "indicator": ev.threat_indicator}),
        ip_address=request.client.host if request and request.client else None
    ))
    db.commit()

    return {"event_id": event_id, "verification_status": clean_st, "message": "Web protection event verdict recorded."}


@router.get(
    "/admin/protection/whatsapp",
    status_code=status.HTTP_200_OK,
    summary="WhatsApp Protection Reports & Detections",
    description="User-submitted WhatsApp scam reports and related detections. Clearly separates user reports from automated detections."
)
def admin_protection_whatsapp(
    limit: int = Query(50, ge=1, le=200),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    whatsapp_reports = (
        db.query(CommunityReport)
        .filter(or_(
            CommunityReport.indicator_type.ilike("%WHATSAPP%"),
            CommunityReport.category.ilike("%WHATSAPP%"),
            CommunityReport.description.ilike("%whatsapp%")
        ))
        .order_by(desc(CommunityReport.created_at))
        .limit(limit)
        .all()
    )
    whatsapp_events = (
        db.query(SecurityEvent)
        .filter(or_(
            SecurityEvent.event_type.ilike("%WHATSAPP%"),
            SecurityEvent.description.ilike("%whatsapp%")
        ))
        .order_by(desc(SecurityEvent.created_at))
        .limit(limit)
        .all()
    )
    whatsapp_complaints = (
        db.query(CybercrimeComplaint)
        .filter(CybercrimeComplaint.description.ilike("%whatsapp%"))
        .order_by(desc(CybercrimeComplaint.created_at))
        .limit(25)
        .all()
    )

    return {
        "stats": {
            "user_submitted_reports": len(whatsapp_reports),
            "detected_events": len(whatsapp_events),
            "related_complaints": len(whatsapp_complaints),
            "privacy_notice": "Cyber Raksha AI respects Android privacy boundaries and does not read private WhatsApp chats automatically; entries reflect user-submitted reports and shared-link scans."
        },
        "user_reports": [
            {
                "id": r.id,
                "indicator": r.indicator,
                "indicator_type": r.indicator_type,
                "category": r.category,
                "description": r.description,
                "severity": r.severity,
                "verified_status": r.verified_status,
                "report_count": r.report_count,
                "source": "USER_SUBMITTED_REPORT",
                "created_at": r.created_at.isoformat()
            }
            for r in whatsapp_reports
        ],
        "detected_events": [
            {
                "event_id": e.event_id,
                "event_type": e.event_type,
                "severity": e.severity,
                "device_id": e.device_id,
                "threat_indicator": e.threat_indicator,
                "risk_score": e.risk_score,
                "description": e.description,
                "source": "AUTOMATED_SCAN",
                "created_at": e.created_at.isoformat()
            }
            for e in whatsapp_events
        ],
        "related_complaints": [
            {
                "complaint_id": c.complaint_id,
                "complaint_category": c.complaint_category,
                "suspect_identifier": c.suspect_identifier,
                "status": c.status,
                "created_at": c.created_at.isoformat()
            }
            for c in whatsapp_complaints
        ]
    }


# ---------------------------------------------------------------------------
# Section M: Complaint Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/complaints",
    status_code=status.HTTP_200_OK,
    summary="Admin Complaint Management Directory",
    description="Lists all citizen cybercrime complaints with search, status, and category filters."
)
def admin_list_complaints(
    search: Optional[str] = Query(None),
    status_filter: Optional[str] = Query(None, alias="status"),
    category: Optional[str] = Query(None),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(CybercrimeComplaint)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(or_(
            CybercrimeComplaint.complaint_id.ilike(s),
            CybercrimeComplaint.suspect_identifier.ilike(s),
            CybercrimeComplaint.description.ilike(s)
        ))
    if status_filter:
        query = query.filter(CybercrimeComplaint.status == status_filter.upper())
    if category:
        query = query.filter(CybercrimeComplaint.complaint_category == category.upper())

    total = query.count()
    offset = (page - 1) * limit
    complaints = query.order_by(desc(CybercrimeComplaint.created_at)).offset(offset).limit(limit).all()

    user_ids = [c.user_id for c in complaints if c.user_id is not None]
    users_map = {u.id: u for u in db.query(User).filter(User.id.in_(user_ids)).all()} if user_ids else {}

    return {
        "total": total,
        "page": page,
        "limit": limit,
        "complaints": [
            {
                "id": c.id,
                "complaint_id": c.complaint_id,
                "user_id": c.user_id,
                "username": users_map[c.user_id].username if c.user_id in users_map else None,
                "device_id": c.device_id,
                "complaint_category": c.complaint_category,
                "suspect_identifier": c.suspect_identifier,
                "financial_loss_inr": c.financial_loss_inr,
                "description": c.description,
                "evidence_summary": c.evidence_summary,
                "status": c.status,
                "verification_level": c.verification_level,
                "is_government_verified": c.is_government_verified,
                "official_ack_number": c.official_ack_number,
                "assigned_admin": getattr(c, "assigned_admin", None),
                "official_notes": c.official_notes,
                "resolution_details": getattr(c, "resolution_details", None),
                "created_at": c.created_at.isoformat(),
                "updated_at": c.updated_at.isoformat()
            }
            for c in complaints
        ]
    }


@router.patch(
    "/admin/complaints/{complaint_id}",
    status_code=status.HTTP_200_OK,
    summary="Update Complaint Investigation Status",
    description="Allows administrator to update complaint status, assign investigator, and record resolution notes."
)
def admin_update_complaint(
    complaint_id: str,
    payload: AdminComplaintUpdateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    complaint = db.query(CybercrimeComplaint).filter(CybercrimeComplaint.complaint_id == complaint_id).first()
    if not complaint:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Complaint '{complaint_id}' not found.")

    valid_statuses = {
        "NEW", "DRAFT", "AWAITING_SUBMISSION", "OFFICIALLY_SUBMITTED",
        "UNDER_REVIEW", "INVESTIGATING", "ESCALATED", "RESOLVED", "REJECTED", "ACTION_TAKEN", "CLOSED"
    }
    now = datetime.now(timezone.utc)
    if payload.status:
        new_st = payload.status.upper().strip()
        if new_st not in valid_statuses:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=f"Invalid status '{new_st}'.")
        complaint.status = new_st

    if payload.assigned_admin is not None:
        complaint.assigned_admin = payload.assigned_admin
    if payload.official_notes is not None:
        complaint.official_notes = payload.official_notes
    if payload.resolution_details is not None:
        complaint.resolution_details = payload.resolution_details
    complaint.updated_at = now

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="COMPLAINT_UPDATED",
        target_type="COMPLAINT",
        target_id=complaint.complaint_id,
        details=json.dumps({
            "status": complaint.status,
            "assigned_admin": complaint.assigned_admin
        }),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()
    db.refresh(complaint)

    if complaint.user_id:
        user = db.query(User).filter(User.id == complaint.user_id).first()
        if user and user.email:
            email_service.send_complaint_status_email(
                user.email, complaint.complaint_id, complaint.status, complaint.official_notes
            )

    return {
        "complaint_id": complaint.complaint_id,
        "status": complaint.status,
        "assigned_admin": complaint.assigned_admin,
        "official_notes": complaint.official_notes,
        "resolution_details": complaint.resolution_details,
        "message": "Complaint updated successfully."
    }


# ---------------------------------------------------------------------------
# Section N: Notification Centre
# ---------------------------------------------------------------------------

@router.get(
    "/admin/notifications",
    status_code=status.HTTP_200_OK,
    summary="Admin Notification History",
    description="Lists notifications dispatched across the platform."
)
def admin_list_notifications(
    limit: int = Query(50, ge=1, le=200),
    category: Optional[str] = Query(None),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    query = db.query(Notification)
    if category:
        query = query.filter(Notification.category == category.upper())
    total = query.count()
    items = query.order_by(desc(Notification.created_at)).limit(limit).all()

    return {
        "total": total,
        "notifications": [
            {
                "id": n.id,
                "device_id": n.device_id,
                "title": n.title,
                "message": n.message,
                "severity": n.severity,
                "category": n.category,
                "recommended_action": n.recommended_action,
                "source_component": n.source_component,
                "is_read": n.is_read,
                "created_at": n.created_at.isoformat()
            }
            for n in items
        ]
    }


@router.post(
    "/admin/notifications/send",
    status_code=status.HTTP_201_CREATED,
    summary="Send Administrative Notification",
    description="Creates and broadcasts a security alert, announcement, or update notice to all users or a targeted device."
)
def admin_send_notification(
    payload: AdminNotificationSendRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    notif_payload = NotificationCreate(
        device_id=payload.target_device_id.strip() if payload.target_device_id else None,
        title=payload.title.strip(),
        message=payload.message.strip(),
        notification_type="ALERT" if payload.severity.upper() in ("HIGH", "CRITICAL") else "INFO",
        severity=payload.severity.upper(),
        category=payload.category.upper(),
        recommended_action=payload.recommended_action,
        source_component="ADMIN_SOC"
    )
    created = notification_service.create_notification(db=db, payload=notif_payload)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="NOTIFICATION_CREATED",
        target_type="NOTIFICATION",
        target_id=str(created.id),
        details=json.dumps({
            "title": created.title,
            "severity": created.severity,
            "target_device_id": created.device_id or "BROADCAST_ALL"
        }),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {
        "id": created.id,
        "title": created.title,
        "severity": created.severity,
        "category": created.category,
        "target_device_id": created.device_id,
        "delivery_note": "Notification persisted and queued for live SSE/device polling.",
        "created_at": created.created_at if isinstance(created.created_at, str) else created.created_at.isoformat()
    }


# ---------------------------------------------------------------------------
# Section O: APK Release Management
# ---------------------------------------------------------------------------

@router.get(
    "/admin/apk-releases",
    status_code=status.HTTP_200_OK,
    summary="List Android APK Releases",
    description="Lists all published and archived Android APK releases."
)
def admin_list_apk_releases(
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    releases = db.query(ApkRelease).order_by(desc(ApkRelease.version_code), desc(ApkRelease.created_at)).all()
    return {
        "total": len(releases),
        "releases": [
            {
                "id": r.id,
                "version_name": r.version_name,
                "version_code": r.version_code,
                "release_notes": r.release_notes,
                "download_url": r.download_url,
                "sha256_checksum": r.sha256_checksum,
                "file_size_mb": r.file_size_mb,
                "status": r.status,
                "is_mandatory_update": r.is_mandatory_update,
                "released_by": r.released_by,
                "created_at": r.created_at.isoformat(),
                "updated_at": r.updated_at.isoformat()
            }
            for r in releases
        ]
    }


@router.post(
    "/admin/apk-releases",
    status_code=status.HTTP_201_CREATED,
    summary="Publish New APK Release",
    description="Publishes a new Android APK release version to the platform registry."
)
def admin_create_apk_release(
    payload: ApkReleaseCreateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    existing = db.query(ApkRelease).filter(ApkRelease.version_name == payload.version_name.strip()).first()
    if existing:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"APK version '{payload.version_name}' already exists."
        )

    now = datetime.now(timezone.utc)
    rel_status = payload.status.upper().strip()
    if rel_status == "ACTIVE":
        db.query(ApkRelease).filter(ApkRelease.status == "ACTIVE").update({"status": "DEPRECATED"})

    release = ApkRelease(
        version_name=payload.version_name.strip(),
        version_code=payload.version_code,
        release_notes=payload.release_notes.strip(),
        download_url=payload.download_url.strip(),
        sha256_checksum=payload.sha256_checksum.strip() if payload.sha256_checksum else None,
        file_size_mb=payload.file_size_mb,
        status=rel_status,
        is_mandatory_update=payload.is_mandatory_update,
        released_by=auth.admin_id,
        created_at=now,
        updated_at=now
    )
    db.add(release)
    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="APK_RELEASE_PUBLISHED",
        target_type="APK_RELEASE",
        target_id=release.version_name,
        details=json.dumps({"version_code": release.version_code, "status": release.status}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()
    db.refresh(release)

    return {
        "id": release.id,
        "version_name": release.version_name,
        "version_code": release.version_code,
        "status": release.status,
        "message": f"APK release {release.version_name} published."
    }


@router.patch(
    "/admin/apk-releases/{release_id}",
    status_code=status.HTTP_200_OK,
    summary="Update APK Release Status",
    description="Updates status or metadata of an existing APK release."
)
def admin_update_apk_release(
    release_id: int,
    payload: ApkReleaseUpdateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    release = db.query(ApkRelease).filter(ApkRelease.id == release_id).first()
    if not release:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"APK release ID {release_id} not found.")

    if payload.status:
        new_status = payload.status.upper().strip()
        if new_status == "ACTIVE":
            db.query(ApkRelease).filter(ApkRelease.id != release_id, ApkRelease.status == "ACTIVE").update({"status": "DEPRECATED"})
        release.status = new_status
    if payload.release_notes is not None:
        release.release_notes = payload.release_notes
    if payload.download_url is not None:
        release.download_url = payload.download_url
    if payload.is_mandatory_update is not None:
        release.is_mandatory_update = payload.is_mandatory_update
    release.updated_at = datetime.now(timezone.utc)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="APK_RELEASE_UPDATED",
        target_type="APK_RELEASE",
        target_id=release.version_name,
        details=json.dumps({"status": release.status}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {"id": release.id, "version_name": release.version_name, "status": release.status, "message": "APK release updated."}


# ---------------------------------------------------------------------------
# Section P: Platform Analytics
# ---------------------------------------------------------------------------

@router.get(
    "/admin/analytics",
    status_code=status.HTTP_200_OK,
    summary="Comprehensive SOC Platform Analytics",
    description="Computes real user, threat, and protection analytics strictly from database records."
)
def admin_analytics(
    days: int = Query(14, ge=1, le=90),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    now = datetime.now(timezone.utc)
    cutoff = now - timedelta(days=days)

    total_users = db.query(User).count()
    dau = db.query(User).filter(User.last_login >= now - timedelta(days=1)).count()
    wau = db.query(User).filter(User.last_login >= now - timedelta(days=7)).count()
    mau = db.query(User).filter(User.last_login >= now - timedelta(days=30)).count()

    # Daily registration & threat trends
    trends = []
    for d_ago in range(days - 1, -1, -1):
        d_start = (now - timedelta(days=d_ago)).replace(hour=0, minute=0, second=0, microsecond=0)
        d_end = d_start + timedelta(days=1)
        new_users = db.query(User).filter(User.created_at >= d_start, User.created_at < d_end).count()
        threats = db.query(SecurityEvent).filter(
            SecurityEvent.created_at >= d_start,
            SecurityEvent.created_at < d_end,
            SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])
        ).count()
        trends.append({
            "date": d_start.strftime("%Y-%m-%d"),
            "label": d_start.strftime("%d %b"),
            "registrations": new_users,
            "threats": threats
        })

    by_severity = dict(
        db.query(SecurityEvent.severity, func.count(SecurityEvent.id))
        .filter(SecurityEvent.created_at >= cutoff)
        .group_by(SecurityEvent.severity)
        .all()
    )
    by_category = dict(
        db.query(SecurityEvent.event_type, func.count(SecurityEvent.id))
        .filter(SecurityEvent.created_at >= cutoff)
        .group_by(SecurityEvent.event_type)
        .all()
    )

    total_events_window = db.query(SecurityEvent).filter(SecurityEvent.created_at >= cutoff).count()
    confirmed_incidents = db.query(SecurityIncident).filter(
        SecurityIncident.is_false_positive == False,
        SecurityIncident.created_at >= cutoff
    ).count()
    false_positives = db.query(SecurityIncident).filter(
        SecurityIncident.is_false_positive == True,
        SecurityIncident.created_at >= cutoff
    ).count()
    warnings_generated = db.query(SecurityEvent).filter(
        SecurityEvent.created_at >= cutoff,
        SecurityEvent.severity.in_(["MEDIUM", "HIGH", "CRITICAL"])
    ).count()
    prevention_actions = db.query(SecurityEvent).filter(
        SecurityEvent.created_at >= cutoff,
        or_(SecurityEvent.is_resolved == True, SecurityEvent.event_type == "BROWSER_BLOCKED_URL")
    ).count()

    return {
        "window_days": days,
        "user_analytics": {
            "total_registered": total_users,
            "daily_active_users": dau,
            "weekly_active_users": wau,
            "monthly_active_users": mau,
            "new_registrations_window": sum(t["registrations"] for t in trends)
        },
        "threat_analytics": {
            "total_threats_window": sum(t["threats"] for t in trends),
            "by_severity": by_severity,
            "by_category": by_category
        },
        "protection_analytics": {
            "total_events_window": total_events_window,
            "warnings_generated": warnings_generated,
            "confirmed_incidents": confirmed_incidents,
            "prevention_actions_recorded": prevention_actions,
            "false_positives": false_positives
        },
        "trends": trends,
        "timestamp": now.isoformat()
    }


# ---------------------------------------------------------------------------
# Section Q: Global Search
# ---------------------------------------------------------------------------

@router.get(
    "/admin/search",
    status_code=status.HTTP_200_OK,
    summary="Global SOC Search",
    description="Searches users, devices, security events, complaints, and incidents."
)
def admin_global_search(
    q: str = Query(..., min_length=2, max_length=100),
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    term = f"%{q.strip()}%"
    users = db.query(User).filter(or_(
        User.username.ilike(term),
        User.full_name.ilike(term),
        User.email.ilike(term)
    )).limit(10).all()

    devices = db.query(Device).filter(or_(
        Device.device_id.ilike(term),
        Device.device_name.ilike(term),
        Device.manufacturer.ilike(term)
    )).limit(10).all()

    events = db.query(SecurityEvent).filter(or_(
        SecurityEvent.event_id.ilike(term),
        SecurityEvent.threat_indicator.ilike(term),
        SecurityEvent.description.ilike(term)
    )).order_by(desc(SecurityEvent.created_at)).limit(10).all()

    complaints = db.query(CybercrimeComplaint).filter(or_(
        CybercrimeComplaint.complaint_id.ilike(term),
        CybercrimeComplaint.suspect_identifier.ilike(term),
        CybercrimeComplaint.description.ilike(term)
    )).order_by(desc(CybercrimeComplaint.created_at)).limit(10).all()

    incidents = db.query(SecurityIncident).filter(or_(
        SecurityIncident.incident_number.ilike(term),
        SecurityIncident.title.ilike(term),
        SecurityIncident.target_or_indicator.ilike(term)
    )).order_by(desc(SecurityIncident.created_at)).limit(10).all()

    return {
        "query": q,
        "users": [{"id": u.id, "username": u.username, "full_name": u.full_name, "role": u.role} for u in users],
        "devices": [{"device_id": d.device_id, "device_name": d.device_name, "status": d.status} for d in devices],
        "events": [{"event_id": e.event_id, "event_type": e.event_type, "severity": e.severity, "threat_indicator": e.threat_indicator} for e in events],
        "complaints": [{"complaint_id": c.complaint_id, "category": c.complaint_category, "status": c.status} for c in complaints],
        "incidents": [{"id": i.id, "incident_number": i.incident_number, "title": i.title, "severity": i.severity, "status": i.status} for i in incidents]
    }


# ---------------------------------------------------------------------------
# Section R: Admin Settings (Non-Secret Configuration)
# ---------------------------------------------------------------------------

_DEFAULT_ADMIN_SETTINGS = {
    "alert_severity_threshold": "HIGH",
    "event_retention_days": "90",
    "auto_incident_correlation": "true",
    "soc_refresh_interval_sec": "30",
    "maintenance_notice": ""
}


@router.get(
    "/admin/settings",
    status_code=status.HTTP_200_OK,
    summary="Get Admin Control Room Settings",
    description="Returns non-secret SOC operational configuration and feature flags."
)
def admin_get_settings(
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    configs = db.query(SystemConfig).filter(SystemConfig.is_encrypted == False).all()
    merged = dict(_DEFAULT_ADMIN_SETTINGS)
    for c in configs:
        if c.config_key in merged:
            merged[c.config_key] = c.config_value

    return {
        "admin_id": auth.admin_id,
        "auth_method": auth.auth_method,
        "settings": merged,
        "feature_flags": feature_flags.get_all_flags(),
        "environment": settings.APP_ENV,
        "version": settings.APP_VERSION
    }


@router.patch(
    "/admin/settings",
    status_code=status.HTTP_200_OK,
    summary="Update Admin Control Room Settings",
    description="Updates allowed SOC operational settings in SystemConfig. Audited."
)
def admin_update_settings(
    payload: AdminSettingsUpdateRequest,
    request: Request,
    auth: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
):
    updated_keys = []
    for k, v in payload.settings.items():
        if k not in _DEFAULT_ADMIN_SETTINGS:
            continue
        rec = db.query(SystemConfig).filter(SystemConfig.config_key == k).first()
        if rec:
            rec.config_value = str(v)
            rec.updated_at = datetime.now(timezone.utc)
        else:
            db.add(SystemConfig(config_key=k, config_value=str(v), description=f"SOC setting {k}", is_encrypted=False))
        updated_keys.append(k)

    db.add(AdminAuditLog(
        admin_identifier=auth.admin_id,
        action="SETTINGS_UPDATED",
        target_type="SYSTEM",
        target_id=",".join(updated_keys) if updated_keys else "NONE",
        details=json.dumps({"updated_keys": updated_keys}),
        ip_address=request.client.host if request.client else None
    ))
    db.commit()

    return {"status": "UPDATED", "updated_keys": updated_keys, "message": "SOC settings saved."}

