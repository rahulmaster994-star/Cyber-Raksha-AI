"""
Cyber Raksha AI - APK Release Management Database Model
Tracks Android APK versions, release notes, checksums, and deployment status.
"""
from datetime import datetime, timezone
from sqlalchemy import Column, Integer, String, Text, Boolean, DateTime, Float
from app.database.base import Base


class ApkRelease(Base):
    __tablename__ = "apk_releases"

    id = Column(Integer, primary_key=True, index=True)
    version_name = Column(String(32), unique=True, index=True, nullable=False)
    version_code = Column(Integer, nullable=False)
    release_notes = Column(Text, nullable=False)
    download_url = Column(String(512), nullable=False)
    sha256_checksum = Column(String(128), nullable=True)
    file_size_mb = Column(Float, nullable=True)
    status = Column(String(32), default="ACTIVE", nullable=False)  # ACTIVE, DEPRECATED, DRAFT
    is_mandatory_update = Column(Boolean, default=False, nullable=False)
    released_by = Column(String(100), default="admin", nullable=False)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), nullable=False)
    updated_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), onupdate=lambda: datetime.now(timezone.utc), nullable=False)

    def __repr__(self) -> str:
        return f"<ApkRelease id={self.id} version={self.version_name} status={self.status}>"
