"""
Cyber Raksha AI - Detection API Routes
Exposes URL threat analysis, model readiness telemetry, and analysis history.
"""
from fastapi import APIRouter, Depends, Request, status, HTTPException
from sqlalchemy.orm import Session

from app.database.session import get_db
from app.models.user import User
from app.api.routes.auth import get_current_user, get_optional_current_user
from app.core.security import validate_safe_url
from app.schemas.detection import (
    URLDetectionRequest,
    URLDetectionResponse,
    DetectionStatusResponse,
    AnalysisHistoryResponse
)
from app.services.detection_service import DetectionService

router = APIRouter(prefix="/detection", tags=["AI Threat Detection"])


@router.post(
    "/url",
    response_model=URLDetectionResponse,
    status_code=status.HTTP_200_OK,
    summary="Analyze URL for Phishing & Threat Indicators",
    description="Processes target URL with real ML model inference, extracts structural features, and returns risk profile."
)
def detect_url_phishing(
    payload: URLDetectionRequest,
    request: Request,
    db: Session = Depends(get_db)
) -> URLDetectionResponse:
    # Security input validation: scheme, length, dangerous protocol checks
    safe_url = validate_safe_url(payload.url)
    payload.url = safe_url
    user = get_optional_current_user(request, db)
    return DetectionService.analyze_url(payload, db, user_id=user.id if user else None)


@router.get(
    "/status",
    response_model=DetectionStatusResponse,
    status_code=status.HTTP_200_OK,
    summary="Get Detection Engine Readiness & Model Telemetry",
    description="Reports model availability, version, loaded algorithm, and metrics summary."
)
def get_detection_status() -> DetectionStatusResponse:
    return DetectionService.get_status()


@router.get(
    "/history",
    response_model=AnalysisHistoryResponse,
    status_code=status.HTTP_200_OK,
    summary="Get Analysis History Records",
    description="Returns genuine stored records of previous analyses from the database."
)
def get_detection_history(
    limit: int = 50,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
) -> AnalysisHistoryResponse:
    is_admin = getattr(current_user, "role", "user") in ("admin", "superadmin")
    return DetectionService.get_history(db, limit=limit, user_id=None if is_admin else current_user.id)

