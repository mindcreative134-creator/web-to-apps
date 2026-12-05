"""Client telemetry & live user activity router (/api/v1/telemetry/*)."""
import json
from typing import Any, Dict, Optional
from fastapi import APIRouter, Depends
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.database import get_db
from app.dependencies import get_optional_current_user
from app.models.community import AppTelemetryDevice, AppTelemetryEvent
from app.models.user import User
from app.schemas.common import ApiResponse
from app.utils.time import utcnow

router = APIRouter(prefix="/telemetry", tags=["Telemetry"])


class TelemetryHeartbeatRequest(BaseModel):
    device_id: str = Field(..., min_length=4, max_length=120)
    app_version: Optional[str] = None
    device_model: Optional[str] = None
    os_version: Optional[str] = None
    current_screen: Optional[str] = None
    last_action: Optional[str] = None
    interval_seconds: int = Field(default=60, ge=0, le=600)
    fcm_token: Optional[str] = None


class TelemetryEventRequest(BaseModel):
    device_id: str = Field(..., min_length=4, max_length=120)
    event_name: str = Field(..., min_length=1, max_length=80)
    screen_name: Optional[str] = None
    app_version: Optional[str] = None
    device_model: Optional[str] = None
    os_version: Optional[str] = None
    metadata: Optional[Dict[str, Any]] = None


def _upsert_device(
    db: Session,
    *,
    device_id: str,
    user: Optional[User],
    app_version: Optional[str],
    device_model: Optional[str],
    os_version: Optional[str],
) -> tuple[AppTelemetryDevice, bool]:
    now = utcnow().replace(tzinfo=None)
    device = db.query(AppTelemetryDevice).filter(AppTelemetryDevice.device_id == device_id).first()
    is_new = device is None
    if is_new:
        device = AppTelemetryDevice(
            device_id=device_id,
            first_install_at=now,
            last_open_at=now,
            last_seen_at=now,
            open_count=1,
            total_active_seconds=0,
        )
        db.add(device)
    if user:
        device.user_id = user.id
        device.user_email = user.email
    if app_version:
        device.app_version = app_version[:60]
    if device_model:
        device.device_model = device_model[:120]
    if os_version:
        device.os_version = os_version[:60]
    device.last_seen_at = now
    device.is_uninstalled = False
    device.uninstalled_at = None
    return device, is_new


@router.post("/heartbeat", response_model=ApiResponse)
def record_telemetry_heartbeat(
    payload: TelemetryHeartbeatRequest,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    """Record live foreground session heartbeat from Android client (logged-in or guest)."""
    now = utcnow().replace(tzinfo=None)
    device, _ = _upsert_device(
        db,
        device_id=payload.device_id.strip(),
        user=current_user,
        app_version=payload.app_version,
        device_model=payload.device_model,
        os_version=payload.os_version,
    )
    device.total_active_seconds = (device.total_active_seconds or 0) + payload.interval_seconds
    if payload.current_screen:
        device.current_screen = payload.current_screen[:100]
    if payload.last_action:
        device.last_action = payload.last_action[:120]
    if payload.fcm_token:
        device.fcm_token = payload.fcm_token[:300]

    if current_user:
        current_user.last_heartbeat_at = now
        current_user.total_online_seconds = (current_user.total_online_seconds or 0) + payload.interval_seconds

    db.commit()
    return ApiResponse(message="Heartbeat logged")


@router.post("/event", response_model=ApiResponse)
def record_telemetry_event(
    payload: TelemetryEventRequest,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    """Record an app open, screen transition, or key feature event."""
    now = utcnow().replace(tzinfo=None)
    device, is_new = _upsert_device(
        db,
        device_id=payload.device_id.strip(),
        user=current_user,
        app_version=payload.app_version,
        device_model=payload.device_model,
        os_version=payload.os_version,
    )
    evt_name = payload.event_name.strip()[:80]
    if evt_name == "app_open" and not is_new:
        device.open_count = (device.open_count or 0) + 1
        device.last_open_at = now
    if payload.screen_name:
        device.current_screen = payload.screen_name[:100]
    device.last_action = evt_name

    db.add(AppTelemetryEvent(
        device_id=device.device_id,
        user_id=current_user.id if current_user else device.user_id,
        user_email=current_user.email if current_user else device.user_email,
        event_name=evt_name,
        screen_name=payload.screen_name[:100] if payload.screen_name else None,
        app_version=payload.app_version[:60] if payload.app_version else device.app_version,
        metadata_json=json.dumps(payload.metadata) if payload.metadata else None,
    ))
    db.commit()
    return ApiResponse(message="Event logged")
