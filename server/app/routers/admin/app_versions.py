from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session
from typing import List, Optional
from pydantic import BaseModel
from datetime import datetime

from app.database import get_db
from app.models.app_version import AppVersion
from app.dependencies import get_current_admin
from app.schemas.common import ApiResponse

router = APIRouter(prefix="/app-versions", tags=["Admin App Versions"])

class VersionCreate(BaseModel):
    version_name: str
    version_code: int
    download_url: str
    update_log: Optional[str] = None
    changelog: Optional[str] = None
    title: Optional[str] = None
    file_size: Optional[int] = 0
    min_version_code: Optional[int] = 0
    is_force_update: bool = False
    is_active: bool = True

def _serialize_version(v: AppVersion) -> dict:
    return {
        "id": v.id,
        "version_name": v.version_name,
        "version_code": v.version_code,
        "download_url": v.download_url,
        "update_log": v.update_log,
        "changelog": v.update_log or "",
        "title": f"v{v.version_name}",
        "file_size": 0,
        "min_version_code": 0,
        "is_force_update": bool(v.is_force_update),
        "is_active": bool(v.is_active),
        "is_published": bool(v.is_active),
        "created_at": v.created_at.isoformat() if v.created_at else None,
    }

@router.get("", response_model=ApiResponse)
def list_versions(db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    versions = db.query(AppVersion).order_by(AppVersion.version_code.desc()).all()
    return ApiResponse(data=[_serialize_version(v) for v in versions])

@router.post("", response_model=ApiResponse)
def create_version(payload: VersionCreate, db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    log_text = payload.update_log if payload.update_log is not None else payload.changelog
    db_version = AppVersion(
        version_name=payload.version_name,
        version_code=payload.version_code,
        download_url=payload.download_url,
        update_log=log_text,
        is_force_update=payload.is_force_update,
        is_active=payload.is_active,
    )
    db.add(db_version)
    db.commit()
    db.refresh(db_version)
    return ApiResponse(data=_serialize_version(db_version))

@router.put("/{version_id}/publish", response_model=ApiResponse)
def toggle_publish(version_id: int, db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    db_version = db.query(AppVersion).filter(AppVersion.id == version_id).first()
    if not db_version:
        raise HTTPException(status_code=404, detail="Version not found")
    
    db_version.is_active = not db_version.is_active
    db.commit()
    db.refresh(db_version)
    return ApiResponse(data=_serialize_version(db_version))
