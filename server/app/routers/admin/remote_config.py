from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session
from typing import List, Optional
from pydantic import BaseModel
from datetime import datetime

from app.database import get_db
from app.models.remote_config import RemoteConfig
from app.dependencies import get_current_admin
from app.schemas.common import ApiResponse

router = APIRouter(prefix="/remote-config", tags=["Admin Config"])

class ConfigCreate(BaseModel):
    key: Optional[str] = None
    value: Optional[str] = None
    config_key: Optional[str] = None
    config_value: Optional[str] = None
    value_type: Optional[str] = "string"
    target_audience: Optional[str] = "all"
    description: Optional[str] = None
    is_active: Optional[bool] = True

class ConfigUpdate(BaseModel):
    value: Optional[str] = None
    config_value: Optional[str] = None
    description: Optional[str] = None

def _serialize_config(c: RemoteConfig) -> dict:
    return {
        "id": c.id,
        "key": c.key,
        "value": c.value,
        "config_key": c.key,
        "config_value": c.value,
        "value_type": "string",
        "target_audience": "all",
        "is_active": True,
        "description": c.description,
        "created_at": c.created_at.isoformat() if c.created_at else None,
    }

@router.get("", response_model=ApiResponse)
def list_configs(db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    configs = db.query(RemoteConfig).all()
    return ApiResponse(data=[_serialize_config(c) for c in configs])

@router.post("", response_model=ApiResponse)
def create_config(payload: ConfigCreate, db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    resolved_key = (payload.key or payload.config_key or "").strip()
    resolved_value = payload.value if payload.value is not None else (payload.config_value or "")
    if not resolved_key:
        raise HTTPException(status_code=422, detail="Config key is required")
    existing = db.query(RemoteConfig).filter(RemoteConfig.key == resolved_key).first()
    if existing:
        raise HTTPException(status_code=400, detail="Config key already exists")
    
    db_config = RemoteConfig(
        key=resolved_key,
        value=resolved_value,
        description=payload.description,
    )
    db.add(db_config)
    db.commit()
    db.refresh(db_config)
    return ApiResponse(data=_serialize_config(db_config))

@router.put("/{config_id}", response_model=ApiResponse)
def update_config(config_id: int, payload: ConfigUpdate, db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    db_config = db.query(RemoteConfig).filter(RemoteConfig.id == config_id).first()
    if not db_config:
        raise HTTPException(status_code=404, detail="Config not found")
    
    resolved_value = payload.value if payload.value is not None else payload.config_value
    if resolved_value is not None:
        db_config.value = resolved_value
    if payload.description is not None:
        db_config.description = payload.description
    
    db.commit()
    db.refresh(db_config)
    return ApiResponse(data=_serialize_config(db_config))

@router.delete("/{config_id}", response_model=ApiResponse)
def delete_config(config_id: int, db: Session = Depends(get_db), admin = Depends(get_current_admin)):
    db_config = db.query(RemoteConfig).filter(RemoteConfig.id == config_id).first()
    if not db_config:
        raise HTTPException(status_code=404, detail="Config not found")
    
    db.delete(db_config)
    db.commit()
    return ApiResponse(message="Config deleted successfully")
