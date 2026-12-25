"""
backend/app/api/routes/audio.py
FastAPI routes for Stage 4: Voice Deepfake & Audio Impersonation Detection.
"""
from fastapi import APIRouter, Depends, Request, UploadFile, File, HTTPException, status
from sqlalchemy.orm import Session

from app.database.session import get_db
from app.models.user import User
from app.api.routes.auth import get_current_user, get_optional_current_user
from app.services.audio_service import AudioService
from app.schemas.audio import AudioAnalysisResponse, AudioStatusResponse
from app.schemas.detection import AnalysisHistoryResponse, AnalysisHistoryItem

router = APIRouter(prefix="/audio", tags=["Stage 4: Audio Deepfake Detection"])


@router.post(
    "/analyze",
    response_model=AudioAnalysisResponse,
    status_code=status.HTTP_200_OK,
    summary="Analyze Audio for AI Voice Cloning & Impersonation",
    description="Upload a WAV audio recording (e.g. suspicious phone call or voice note) to detect synthetic speech, deepfake artifacts, and cloning indicators."
)
async def analyze_audio(
    request: Request,
    file: UploadFile = File(..., description="WAV format audio recording to analyze"),
    db: Session = Depends(get_db)
):
    user = get_optional_current_user(request, db)
    return await AudioService.analyze_audio_upload(file, db, user_id=user.id if user else None)


@router.get(
    "/status",
    response_model=AudioStatusResponse,
    status_code=status.HTTP_200_OK,
    summary="Audio Detection Model Status",
    description="Returns telemetry and status of the Voice Cloning & Deepfake detection model."
)
def get_audio_status():
    return AudioService.get_status()


@router.get(
    "/history",
    response_model=AnalysisHistoryResponse,
    status_code=status.HTTP_200_OK,
    summary="Audio Analysis History",
    description="Returns recent voice analysis records from the database."
)
def get_audio_history(
    limit: int = 20,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    is_admin = getattr(current_user, "role", "user") in ("admin", "superadmin")
    return AudioService.get_history(db, limit, user_id=None if is_admin else current_user.id)


@router.get(
    "/analysis/{analysis_id}",
    response_model=AnalysisHistoryItem,
    status_code=status.HTTP_200_OK,
    summary="Get Specific Audio Analysis Record",
    description="Retrieve a historical audio analysis record by ID."
)
def get_analysis_by_id(
    analysis_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    is_admin = getattr(current_user, "role", "user") in ("admin", "superadmin")
    record = AudioService.get_analysis_by_id(db, analysis_id, user_id=None if is_admin else current_user.id)
    if not record:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Audio analysis record with ID {analysis_id} not found."
        )
    return record

