from datetime import datetime, timedelta
from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session
from pydantic import BaseModel

from app.database import get_db
from app.models.user import User, UserDevice
from app.models.announcement import Announcement
from app.models.app_version import AppVersion
from app.models.remote_config import RemoteConfig
from app.models.activation_code import ActivationCode, ProTransaction
from app.dependencies import get_current_user, get_optional_current_user
from app.schemas.common import ApiResponse

router = APIRouter(tags=["Client Cloud API"])


# ─── Announcements ───

def _user_matches_audience(audience: Optional[str], current_user: Optional[User]) -> bool:
    aud = (audience or "all").strip().lower()
    if aud in ("", "all"):
        return True
    if current_user is None:
        return aud == "free"
    plan = (current_user.pro_plan or "").lower()
    is_ultra = bool(current_user.is_pro) and plan in ("ultra_monthly", "ultra_yearly", "ultra_lifetime")
    if aud == "ultra":
        return is_ultra
    if aud == "pro":
        return bool(current_user.is_pro)
    if aud == "free":
        return not bool(current_user.is_pro)
    return True


@router.get("/announcements", response_model=ApiResponse)
def get_public_announcements(
    app_version: Optional[str] = None,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db)
):
    """
    Get active system announcements for mobile app.
    """
    now = datetime.utcnow()
    items = db.query(Announcement).filter(
        Announcement.is_active == True
    ).order_by(Announcement.created_at.desc()).limit(20).all()

    result = []
    for item in items:
        if item.start_at and item.start_at > now:
            continue
        if item.end_at and item.end_at < now:
            continue
        if not _user_matches_audience(item.target_audience, current_user):
            continue
        result.append({
            "id": item.id,
            "title": item.title,
            "content": item.content,
            "content_en": item.content_en,
            "display_type": item.display_type or "popup",
            "type": item.display_type or "popup",
            "target_audience": item.target_audience or "all",
            "dismissible": bool(item.dismissible if item.dismissible is not None else True),
            "action_url": item.action_url,
            "action_text": "Open Link" if item.action_url else None,
            "priority": 1,
            "image_url": None,
            "start_at": item.start_at.isoformat() if item.start_at else None,
            "end_at": item.end_at.isoformat() if item.end_at else None,
            "created_at": item.created_at.isoformat() if item.created_at else None,
        })

    return ApiResponse(data=result)


# ─── App Version Check ───

@router.get("/app-version/check", response_model=ApiResponse)
def check_app_version(
    current_version_code: int = Query(..., description="Client app version code"),
    db: Session = Depends(get_db)
):
    """
    Check if a newer app version is available.
    """
    latest = db.query(AppVersion).filter(
        AppVersion.is_active == True
    ).order_by(AppVersion.version_code.desc()).first()

    if not latest or latest.version_code <= current_version_code:
        return ApiResponse(data={"has_update": False})

    return ApiResponse(
        data={
            "has_update": True,
            "version_code": latest.version_code,
            "version_name": latest.version_name,
            "title": f"New Version {latest.version_name} Available",
            "changelog": latest.update_log,
            "download_url": latest.download_url,
            "is_force_update": latest.is_force_update
        }
    )


# ─── Remote Config ───

@router.get("/remote-config", response_model=ApiResponse)
def get_remote_config(db: Session = Depends(get_db)):
    """
    Get active remote configurations.
    """
    configs = db.query(RemoteConfig).all()
    config_dict = {c.key: c.value for c in configs}
    return ApiResponse(data={"configs": config_dict, **config_dict})


# ─── Activation Codes ───

class RedeemRequest(BaseModel):
    code: str
    device_id: Optional[str] = None


@router.post("/activation/preview", response_model=ApiResponse)
def preview_activation_code(
    payload: RedeemRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Preview what benefits an activation code will grant.
    """
    code_str = payload.code.strip()
    code_obj = db.query(ActivationCode).filter(ActivationCode.code == code_str).first()
    
    if not code_obj:
        raise HTTPException(status_code=404, detail="Activation code not found")
        
    if code_obj.status != "unused":
        raise HTTPException(status_code=400, detail=f"Code is already {code_obj.status}")

    return ApiResponse(
        data={
            "current_tier": current_user.pro_plan or "free",
            "current_plan": current_user.pro_plan or "free",
            "current_expires_at": current_user.pro_expires_at.isoformat() if current_user.pro_expires_at else None,
            "current_is_lifetime": False,
            "new_tier": code_obj.plan_type,
            "new_plan": code_obj.plan_type,
            "new_expires_at": (datetime.utcnow() + timedelta(days=code_obj.duration_days)).isoformat(),
            "new_is_lifetime": code_obj.duration_days >= 3650,
            "is_upgrade": True,
            "code_tier": code_obj.plan_type,
            "code_plan_type": code_obj.plan_type,
            "duration_days": code_obj.duration_days
        }
    )


@router.post("/activation/redeem", response_model=ApiResponse)
def redeem_activation_code(
    payload: RedeemRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Redeem activation code to activate or extend Pro membership.
    """
    code_str = payload.code.strip()
    code_obj = db.query(ActivationCode).filter(ActivationCode.code == code_str).first()

    if not code_obj:
        raise HTTPException(status_code=404, detail="Invalid activation code")

    if code_obj.status != "unused":
        raise HTTPException(status_code=400, detail=f"Activation code has already been {code_obj.status}")

    code_obj.status = "used"
    code_obj.used_by = current_user.id
    code_obj.used_at = datetime.utcnow()

    # Apply Pro subscription
    current_user.is_pro = True
    current_user.pro_plan = code_obj.plan_type
    
    start_time = current_user.pro_expires_at if (current_user.pro_expires_at and current_user.pro_expires_at > datetime.utcnow()) else datetime.utcnow()
    current_user.pro_expires_at = start_time + timedelta(days=code_obj.duration_days)

    # Record transaction
    transaction = ProTransaction(
        user_id=current_user.id,
        type="activation_code",
        plan_type=code_obj.plan_type,
        activation_code=code_str,
        pro_start=start_time,
        note=f"Redeemed code {code_str} for {code_obj.duration_days} days"
    )
    db.add(transaction)
    db.commit()
    db.refresh(current_user)

    return ApiResponse(
        message=f"Successfully activated {code_obj.plan_type.upper()} for {code_obj.duration_days} days!",
        data={
            "plan_type": code_obj.plan_type,
            "duration_days": code_obj.duration_days,
            "expires_at": current_user.pro_expires_at.isoformat()
        }
    )


@router.get("/activation/history", response_model=ApiResponse)
def get_activation_history(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Get user's past activation history.
    """
    history = db.query(ProTransaction).filter(
        ProTransaction.user_id == current_user.id
    ).order_by(ProTransaction.created_at.desc()).all()

    result = []
    for tx in history:
        result.append({
            "id": tx.id,
            "type": tx.type,
            "plan_type": tx.plan_type,
            "activation_code": tx.activation_code,
            "created_at": tx.created_at.isoformat() if tx.created_at else None,
            "note": tx.note
        })

    return ApiResponse(data=result)


@router.get("/user/devices", response_model=ApiResponse)
@router.get("/activation/devices", response_model=ApiResponse)
def get_user_devices(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Get active devices bound to user account.
    """
    devices = db.query(UserDevice).filter(
        UserDevice.user_id == current_user.id,
        UserDevice.is_active == True
    ).all()

    result = []
    for d in devices:
        result.append({
            "id": d.id,
            "device_id": d.device_id,
            "device_name": d.device_name or "Unknown Device",
            "device_os": d.device_os or "Android",
            "app_version": d.app_version or "1.0",
            "is_active": d.is_active,
            "last_active_at": d.last_active_at.isoformat() if d.last_active_at else None
        })

    return ApiResponse(data=result)


@router.delete("/user/devices/{device_id}", response_model=ApiResponse)
@router.delete("/activation/devices/{device_id}", response_model=ApiResponse)
def remove_user_device(
    device_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Unbind a device from user account.
    """
    device = db.query(UserDevice).filter(
        UserDevice.id == device_id,
        UserDevice.user_id == current_user.id
    ).first()

    if not device:
        raise HTTPException(status_code=404, detail="Device not found")

    device.is_active = False
    db.commit()

    return ApiResponse(message="Device removed successfully")
