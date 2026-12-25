"""
Cyber Raksha AI - Live Detection/Blocked Feed & Anonymised Public Summary Routes.
- GET /public/live-summary: anonymised aggregate counters ONLY (never PII / messages / device IDs).
- GET /admin/live-feed: authenticated SOC feed with event type, severity, action_taken, source, time.
"""
from datetime import datetime, timezone
from typing import Dict, Any, List
from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session
from sqlalchemy import func, desc

from app.database.session import get_db
from app.models.security_event import SecurityEvent
from app.models.analysis_history import AnalysisHistory
from app.models.threat_intel import ThreatIndicator
from app.api.routes.admin import require_admin_access, AdminAuthContext

router = APIRouter(tags=["Live SOC Feed & Public Aggregate Summary"])

FEATURE_MODULES = [
    {"id": "call_shield", "name": "Call Fraud Shield", "phase": "Phase A", "status": "ACTIVE"},
    {"id": "dns_vpn", "name": "DNS Web Shield + Strict Mode", "phase": "Phase A + Addendum", "status": "ACTIVE"},
    {"id": "sms_dlt", "name": "SMS + DLT Allowlist & 8 Pattern Packs", "phase": "Phase A + B", "status": "ACTIVE"},
    {"id": "upi_qr", "name": "UPI / QR Checker (ML Kit + Camera)", "phase": "Phase C + Addendum", "status": "ACTIVE"},
    {"id": "ocr_scan", "name": "Screenshot OCR Scam Scanner", "phase": "Addendum", "status": "ACTIVE"},
    {"id": "apk_remote", "name": "APK, Fake-Bank & Remote-Access Scan", "phase": "Phase C + Addendum", "status": "ACTIVE"},
    {"id": "email_check", "name": "Email Spoofing Checker", "phase": "Phase C", "status": "ACTIVE"},
    {"id": "sim_swap", "name": "SIM-Swap Guidance & Family Code Word", "phase": "Phase C + Addendum", "status": "ACTIVE"},
    {"id": "languages_24", "name": "24 Indian Languages + RTL (ur/sd/ks)", "phase": "UI Brief 9b", "status": "ACTIVE"},
]


def _classify_action(event_type: str, severity: str) -> str:
    et = (event_type or "").upper()
    if any(k in et for k in ("BLOCK", "SINKHOLE", "REJECT", "INTERCEPT")):
        return "BLOCKED"
    if any(k in et for k in ("WARN", "SUSPICIOUS", "ALERT", "DETECT", "HIGH", "CRITICAL")):
        return "WARNED"
    if (severity or "").upper() in ("CRITICAL", "HIGH"):
        return "WARNED"
    return "ALLOWED"


@router.get(
    "/public/live-summary",
    status_code=status.HTTP_200_OK,
    summary="Public Anonymised Aggregate Protection Summary",
    description="Returns aggregate counters only. Never exposes personal data, message text, numbers, or device IDs."
)
def get_public_live_summary(db: Session = Depends(get_db)) -> Dict[str, Any]:
    now = datetime.now(timezone.utc)
    start_of_day = datetime(now.year, now.month, now.day, tzinfo=timezone.utc)

    blocked_total = (
        db.query(func.count(SecurityEvent.id))
        .filter(
            (SecurityEvent.event_type.ilike("%BLOCK%")) |
            (SecurityEvent.event_type.ilike("%SINKHOLE%")) |
            (SecurityEvent.event_type.ilike("%INTERCEPT%"))
        )
        .scalar() or 0
    )
    blocked_today = (
        db.query(func.count(SecurityEvent.id))
        .filter(
            SecurityEvent.created_at >= start_of_day,
            (
                (SecurityEvent.event_type.ilike("%BLOCK%")) |
                (SecurityEvent.event_type.ilike("%SINKHOLE%")) |
                (SecurityEvent.event_type.ilike("%INTERCEPT%"))
            )
        )
        .scalar() or 0
    )
    warnings_today = (
        db.query(func.count(SecurityEvent.id))
        .filter(
            SecurityEvent.created_at >= start_of_day,
            SecurityEvent.severity.in_(["HIGH", "CRITICAL"])
        )
        .scalar() or 0
    )
    total_scans = db.query(func.count(AnalysisHistory.id)).scalar() or 0
    active_indicators = (
        db.query(func.count(ThreatIndicator.id))
        .filter(ThreatIndicator.is_active == True)
        .scalar() or 0
    )

    return {
        "blocked_total": int(blocked_total),
        "blocked_today": int(blocked_today),
        "warnings_today": int(warnings_today),
        "total_scans": int(total_scans),
        "active_threat_indicators": int(active_indicators),
        "supported_languages_count": 24,
        "feature_modules": FEATURE_MODULES,
        "anonymised": True,
        "updated_at": now.isoformat(),
    }


@router.get(
    "/admin/live-feed",
    status_code=status.HTTP_200_OK,
    summary="Authenticated Admin Live SOC Event Feed",
    description="Returns recent detected/blocked/warned events for authenticated SOC operators only."
)
def get_admin_live_feed(
    limit: int = Query(30, ge=1, le=100),
    _admin: AdminAuthContext = Depends(require_admin_access),
    db: Session = Depends(get_db)
) -> Dict[str, Any]:
    rows = (
        db.query(SecurityEvent)
        .order_by(desc(SecurityEvent.created_at))
        .limit(limit)
        .all()
    )
    events: List[Dict[str, Any]] = [
        {
            "id": r.id,
            "event_type": r.event_type,
            "severity": (r.severity or "INFO").upper(),
            "action_taken": _classify_action(r.event_type, r.severity),
            "source_component": r.source_component,
            "timestamp": r.created_at.isoformat() if r.created_at else None,
        }
        for r in rows
    ]
    return {
        "count": len(events),
        "events": events,
        "updated_at": datetime.now(timezone.utc).isoformat(),
    }
