from datetime import datetime, timedelta
from fastapi import APIRouter, Depends, HTTPException, status, Request
from sqlalchemy.orm import Session
from pydantic import BaseModel, EmailStr
from typing import Optional, List
import random
import string

from app.database import get_db
from app.models.user import User, UserDevice, LoginLog
from app.utils.password_crypto import verify_password, get_password_hash
from app.config import get_settings
from jose import jwt
from app.services.email_service import email_service
from app.dependencies import get_current_user
from app.utils.security import create_access_token
from app.schemas.common import ApiResponse

router = APIRouter(prefix="/auth", tags=["Authentication"])
settings = get_settings()


# ─── Pydantic Request Models ───

class LoginRequest(BaseModel):
    account: str
    password: str
    device_id: Optional[str] = None
    device_name: Optional[str] = None
    device_os: Optional[str] = None
    app_version: Optional[str] = None


class RegisterRequest(BaseModel):
    email: str
    username: str
    password: str
    verification_code: Optional[str] = None


class SendCodeRequest(BaseModel):
    email: str


class ForgotPasswordRequest(BaseModel):
    email: str


class ResetPasswordRequest(BaseModel):
    email: str
    code: str
    new_password: str


class RefreshRequest(BaseModel):
    refresh_token: str


class LogoutRequest(BaseModel):
    device_id: Optional[str] = None


class GoogleLoginRequest(BaseModel):
    id_token: str
    device_id: Optional[str] = None
    device_name: Optional[str] = None
    device_os: Optional[str] = None
    app_version: Optional[str] = None


# ─── Helper Functions ───

def user_to_dict(user: User) -> dict:
    return {
        "id": user.id,
        "email": user.email,
        "username": user.username,
        "avatar_url": user.avatar_url,
        "is_admin": user.is_admin,
        "is_pro": user.is_pro or False,
        "pro_plan": user.pro_plan or "free",
        "max_devices": user.max_devices or 2,
        "apps_created": user.apps_created or 0,
        "apks_built": user.apks_built or 0
    }


def make_tokens_dict(user: User) -> dict:
    access_token = create_access_token(data={"sub": user.email, "is_admin": user.is_admin})
    return {
        "access_token": access_token,
        "refresh_token": access_token,
        "expires_in": settings.ACCESS_TOKEN_EXPIRE_MINUTES * 60
    }


# ─── Auth Endpoints ───

@router.post("/send-code", response_model=ApiResponse)
def send_verification_code(payload: SendCodeRequest, db: Session = Depends(get_db)):
    """
    Generate and send a 6-digit verification code to the given email.
    """
    email = payload.email.strip().lower()
    if not email or "@" not in email:
        raise HTTPException(status_code=400, detail="Invalid email address")
    
    code = f"{random.randint(100000, 999999)}"
    
    # Check if user exists, and store code
    user = db.query(User).filter(User.email == email).first()
    if user:
        user.verification_code = code
        db.commit()
    
    # Send email (or log to console)
    email_service.send_verification_email(email, code)
    
    return ApiResponse(
        message="Verification code sent successfully",
        data={"email": email}
    )


@router.post("/register", response_model=ApiResponse)
def register(payload: RegisterRequest, db: Session = Depends(get_db)):
    """
    Register a new user account and return access tokens.
    """
    email = payload.email.strip().lower()
    username = payload.username.strip()
    
    if not email or not username or not payload.password:
        raise HTTPException(status_code=400, detail="Please fill in all required fields")
    
    # Check if email or username is already registered
    existing_user = db.query(User).filter(
        (User.email == email) | (User.username == username)
    ).first()
    
    if existing_user:
        if existing_user.email.lower() == email:
            raise HTTPException(status_code=400, detail="Email is already registered")
        else:
            raise HTTPException(status_code=400, detail="Username is already taken")
    
    new_user = User(
        email=email,
        username=username,
        password_hash=get_password_hash(payload.password),
        is_active=True,
        is_pro=False,
        pro_plan="free",
        max_devices=2
    )
    
    db.add(new_user)
    db.commit()
    db.refresh(new_user)

    return ApiResponse(
        message="Account created successfully",
        data={
            "user": user_to_dict(new_user),
            "tokens": make_tokens_dict(new_user)
        }
    )


@router.post("/login", response_model=ApiResponse)
def login(payload: LoginRequest, db: Session = Depends(get_db)):
    """
    Authenticate user by username or email and password.
    """
    account = payload.account.strip()
    
    user = db.query(User).filter(
        (User.email == account.lower()) | (User.username == account)
    ).first()
    
    stored_hash = user.password_hash or user.hashed_password or "" if user else ""
    
    if not user or not verify_password(payload.password, stored_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Incorrect username/email or password",
            headers={"WWW-Authenticate": "Bearer"},
        )
    
    if not user.is_active:
        raise HTTPException(status_code=403, detail="Account disabled. Please contact support.")

    # Update login metrics
    user.last_login_at = datetime.utcnow()
    user.login_count = (user.login_count or 0) + 1
    
    # Register / update device if provided
    if payload.device_id:
        device = db.query(UserDevice).filter(UserDevice.device_id == payload.device_id).first()
        if device:
            device.user_id = user.id
            device.device_name = payload.device_name or device.device_name
            device.device_os = payload.device_os or device.device_os
            device.app_version = payload.app_version or device.app_version
            device.is_active = True
            device.last_active_at = datetime.utcnow()
        else:
            new_device = UserDevice(
                user_id=user.id,
                device_id=payload.device_id,
                device_name=payload.device_name,
                device_os=payload.device_os,
                app_version=payload.app_version,
                is_active=True
            )
            db.add(new_device)
            
    # Record login log
    try:
        log = LoginLog(user_id=user.id, login_type="password", success=True)
        db.add(log)
    except Exception:
        pass

    db.commit()
    db.refresh(user)

    return ApiResponse(
        message="Login successful",
        data={
            "user": user_to_dict(user),
            "tokens": make_tokens_dict(user)
        }
    )


@router.post("/forgot-password", response_model=ApiResponse)
def forgot_password(payload: ForgotPasswordRequest, db: Session = Depends(get_db)):
    """
    Send a 6-digit password reset verification code to user email.
    """
    email = payload.email.strip().lower()
    user = db.query(User).filter(User.email == email).first()
    
    if not user:
        raise HTTPException(status_code=404, detail="No account found with this email address")
    
    code = f"{random.randint(100000, 999999)}"
    user.verification_code = code
    db.commit()
    
    email_service.send_verification_email(email, code)
    
    return ApiResponse(
        message="Verification code sent to your email",
        data={"email": email}
    )


@router.post("/reset-password", response_model=ApiResponse)
def reset_password(payload: ResetPasswordRequest, db: Session = Depends(get_db)):
    """
    Reset user password using the verification code and return new access tokens.
    """
    email = payload.email.strip().lower()
    user = db.query(User).filter(User.email == email).first()
    
    if not user:
        raise HTTPException(status_code=404, detail="User not found")
    
    if not user.verification_code or user.verification_code != payload.code.strip():
        raise HTTPException(status_code=400, detail="Invalid or expired verification code")
    
    if len(payload.new_password) < 6:
        raise HTTPException(status_code=400, detail="Password must be at least 6 characters")
    
    user.password_hash = get_password_hash(payload.new_password)
    user.verification_code = None
    user.token_version = (user.token_version or 0) + 1
    db.commit()
    db.refresh(user)
    
    return ApiResponse(
        message="Password reset successfully",
        data={
            "user": user_to_dict(user),
            "tokens": make_tokens_dict(user)
        }
    )


@router.post("/refresh", response_model=ApiResponse)
def refresh_token(payload: RefreshRequest, db: Session = Depends(get_db)):
    """
    Refresh access token using valid refresh token.
    """
    try:
        token_data = jwt.decode(payload.refresh_token, settings.SECRET_KEY, algorithms=[settings.ALGORITHM])
        email = token_data.get("sub")
        if not email:
            raise HTTPException(status_code=401, detail="Invalid token payload")
        
        user = db.query(User).filter(User.email == email).first()
        if not user or not user.is_active:
            raise HTTPException(status_code=401, detail="User inactive or not found")
            
        return ApiResponse(
            data=make_tokens_dict(user)
        )
    except Exception:
        raise HTTPException(status_code=401, detail="Invalid or expired refresh token")


@router.post("/logout", response_model=ApiResponse)
def logout(
    payload: Optional[LogoutRequest] = None,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Log out current session/device.
    """
    if payload and payload.device_id:
        device = db.query(UserDevice).filter(
            UserDevice.user_id == current_user.id,
            UserDevice.device_id == payload.device_id
        ).first()
        if device:
            device.is_active = False
            db.commit()
            
    return ApiResponse(message="Logged out successfully")


@router.post("/logout-all", response_model=ApiResponse)
def logout_all(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    """
    Invalidate all active sessions across all devices.
    """
    current_user.token_version = (current_user.token_version or 0) + 1
    
    db.query(UserDevice).filter(UserDevice.user_id == current_user.id).update({"is_active": False})
    db.commit()
    
    return ApiResponse(message="Logged out from all devices successfully")


@router.post("/verify-email", response_model=ApiResponse)
def verify_email(email: str, code: str, db: Session = Depends(get_db)):
    """
    Verify user email with code.
    """
    user = db.query(User).filter(User.email == email.strip().lower()).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found")
    
    if user.verification_code == code.strip():
        user.is_active = True
        user.verification_code = None
        db.commit()
        return ApiResponse(message="Account verified successfully")
    else:
        raise HTTPException(status_code=400, detail="Invalid verification code")


@router.post("/google", response_model=ApiResponse)
def google_login(payload: GoogleLoginRequest, db: Session = Depends(get_db)):
    """
    Google OAuth 2.0 Login / Register.
    """
    from google.oauth2 import id_token as google_id_token
    from google.auth.transport import requests as google_requests

    try:
        token_info = google_id_token.verify_oauth2_token(
            payload.id_token,
            google_requests.Request(),
            settings.GOOGLE_CLIENT_ID if settings.GOOGLE_CLIENT_ID else None
        )
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Invalid Google ID Token: {str(e)}"
        )

    email = token_info.get("email")
    if not email:
        raise HTTPException(status_code=400, detail="Google token does not contain an email address")

    email = email.lower()
    name = token_info.get("name") or email.split("@")[0]
    picture = token_info.get("picture")

    user = db.query(User).filter(
        (User.email == email) | (User.google_email == email)
    ).first()

    if not user:
        base_username = email.split("@")[0]
        username = base_username
        counter = 1
        while db.query(User).filter(User.username == username).first():
            username = f"{base_username}_{counter}"
            counter += 1

        user = User(
            email=email,
            username=username,
            google_email=email,
            avatar_url=picture,
            is_active=True,
            is_pro=False,
            pro_plan="free",
            max_devices=2
        )
        db.add(user)
        db.commit()
        db.refresh(user)
    else:
        if picture and not user.avatar_url:
            user.avatar_url = picture
        if not user.google_email:
            user.google_email = email
        if not user.is_active:
            user.is_active = True
        db.commit()
        db.refresh(user)

    return ApiResponse(
        message="Google login successful",
        data={
            "user": user_to_dict(user),
            "tokens": make_tokens_dict(user)
        }
    )
