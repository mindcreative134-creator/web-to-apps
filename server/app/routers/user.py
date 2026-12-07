import os
import shutil
from datetime import datetime
from typing import Optional
from fastapi import APIRouter, Depends, HTTPException, status, UploadFile, File, Form
from sqlalchemy.orm import Session
from pydantic import BaseModel

from app.database import get_db
from app.models.user import User
from app.dependencies import get_current_user
from app.utils.password_crypto import verify_password, get_password_hash
from app.schemas.common import ApiResponse
from app.routers.auth import user_to_dict

router = APIRouter(prefix="/user", tags=["User Profile"])


# ─── Pydantic Request Models ───

class UpdateProfileRequest(BaseModel):
    username: Optional[str] = None
    avatar_url: Optional[str] = None


class ChangePasswordRequest(BaseModel):
    current_password: str
    new_password: str


class DeleteAccountRequest(BaseModel):
    password: str
    reason: Optional[str] = None


class BindEmailRequest(BaseModel):
    email: str
    verification_code: str


class ApplyReferralRequest(BaseModel):
    code: str


class FcmTokenRequest(BaseModel):
    fcm_token: str


# ─── User Profile Endpoints ───

@router.get("/profile", response_model=ApiResponse)
def get_profile(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Get current logged-in user profile.
    """
    from app.services.referral_service import ensure_referral_code
    ensure_referral_code(current_user, db, commit=True)
    return ApiResponse(
        data=user_to_dict(current_user)
    )


@router.put("/profile", response_model=ApiResponse)
def update_profile(
    payload: UpdateProfileRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Update username or avatar for current user.
    """
    if payload.username is not None:
        new_username = payload.username.strip()
        if new_username and new_username != current_user.username:
            # Check if taken
            existing = db.query(User).filter(
                User.username == new_username,
                User.id != current_user.id
            ).first()
            if existing:
                raise HTTPException(status_code=400, detail="Username is already in use")
            current_user.username = new_username

    if payload.avatar_url is not None:
        current_user.avatar_url = payload.avatar_url.strip()

    db.commit()
    db.refresh(current_user)

    return ApiResponse(
        message="Profile updated successfully",
        data=user_to_dict(current_user)
    )


@router.get("/pro-status", response_model=ApiResponse)
def get_pro_status(current_user: User = Depends(get_current_user)):
    """
    Get current user Pro membership status.
    """
    days_remaining = None
    if current_user.pro_expires_at:
        diff = (current_user.pro_expires_at - datetime.utcnow()).days
        days_remaining = max(0, diff)
    elif current_user.is_pro:
        # Lifetime or active without fixed expiry
        days_remaining = 3650

    return ApiResponse(
        data={
            "is_pro": current_user.is_pro or False,
            "pro_plan": current_user.pro_plan or "free",
            "is_active": current_user.is_active,
            "days_remaining": days_remaining
        }
    )


@router.put("/password", response_model=ApiResponse)
def change_password(
    payload: ChangePasswordRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Change user password. Invalidates existing tokens.
    """
    stored_hash = current_user.password_hash or current_user.hashed_password or ""
    if not verify_password(payload.current_password, stored_hash):
        raise HTTPException(status_code=400, detail="Current password is incorrect")

    if len(payload.new_password) < 6:
        raise HTTPException(status_code=400, detail="New password must be at least 6 characters")

    current_user.password_hash = get_password_hash(payload.new_password)
    current_user.token_version = (current_user.token_version or 0) + 1
    db.commit()

    return ApiResponse(message="Password changed successfully. Please log in again.")


@router.delete("/account", response_model=ApiResponse)
def delete_account(
    payload: DeleteAccountRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Permanently delete account (Google Play compliant).
    """
    stored_hash = current_user.password_hash or current_user.hashed_password or ""
    if not verify_password(payload.password, stored_hash):
        raise HTTPException(status_code=400, detail="Password verification failed")

    db.delete(current_user)
    db.commit()

    return ApiResponse(message="Your account has been deleted successfully")


@router.post("/avatar", response_model=ApiResponse)
async def upload_avatar(
    file: UploadFile = File(...),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Upload user avatar image.
    """
    os.makedirs("uploads/avatars", exist_ok=True)
    ext = file.filename.split(".")[-1] if "." in file.filename else "jpg"
    filename = f"user_{current_user.id}_{int(datetime.utcnow().timestamp())}.{ext}"
    filepath = os.path.join("uploads/avatars", filename)

    with open(filepath, "wb") as buffer:
        shutil.copyfileobj(file.file, buffer)

    avatar_url = f"/uploads/avatars/{filename}"
    current_user.avatar_url = avatar_url
    db.commit()
    db.refresh(current_user)

    return ApiResponse(
        message="Avatar uploaded successfully",
        data={
            "avatar_url": avatar_url,
            "avatar_url_github": None,
            "avatar_url_gitee": None
        }
    )


@router.post("/heartbeat", response_model=ApiResponse)
def record_heartbeat(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Heartbeat to track online activity.
    """
    current_user.last_heartbeat_at = datetime.utcnow()
    current_user.total_online_seconds = (current_user.total_online_seconds or 0) + 60
    db.commit()

    return ApiResponse(message="Heartbeat recorded")


@router.post("/fcm-token", response_model=ApiResponse)
def register_user_fcm_token(
    payload: FcmTokenRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """Register or update the user's Firebase Cloud Messaging token."""
    token_val = (payload.fcm_token or "").strip()
    if not token_val:
        raise HTTPException(status_code=400, detail="fcm_token is required")
    current_user.fcm_token = token_val
    db.commit()
    return ApiResponse(message="FCM token registered")


@router.post("/bind-email", response_model=ApiResponse)
def bind_email(
    payload: BindEmailRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Bind email address with verification code.
    """
    email = payload.email.strip().lower()
    if not email or "@" not in email:
        raise HTTPException(status_code=400, detail="Invalid email address")

    if current_user.verification_code != payload.verification_code.strip():
        raise HTTPException(status_code=400, detail="Invalid verification code")

    # Check if email is already taken by another account
    existing = db.query(User).filter(User.email == email, User.id != current_user.id).first()
    if existing:
        raise HTTPException(status_code=400, detail="Email is already used by another account")

    current_user.email = email
    current_user.verification_code = None
    db.commit()
    db.refresh(current_user)

    return ApiResponse(
        message="Email bound successfully",
        data=user_to_dict(current_user)
    )


@router.get("/referral", response_model=ApiResponse)
def get_referral_info(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Get user's referral code, invited count, bonus Pro days, tier plan, and invite history.
    """
    from app.services.referral_service import get_referral_summary

    return ApiResponse(data=get_referral_summary(current_user, db))


@router.post("/referral/apply", response_model=ApiResponse)
def apply_referral(
    payload: ApplyReferralRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Apply a friend's referral code to unlock +7 Days Pro for invitee and reward the referrer.
    """
    from app.services.referral_service import apply_referral_code, get_referral_summary

    result = apply_referral_code(current_user, payload.code, db)
    summary = get_referral_summary(current_user, db)
    return ApiResponse(
        message=result["message"],
        data={
            "user": user_to_dict(current_user),
            "referral": summary,
            "reward": result,
        }
    )
