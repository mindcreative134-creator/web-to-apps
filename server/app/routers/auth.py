from datetime import datetime, timedelta
from fastapi import APIRouter, Depends, HTTPException, status, Request
from fastapi.responses import HTMLResponse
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
    referral_code: Optional[str] = None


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


class GoogleExchangeRequest(BaseModel):
    code: str
    code_verifier: Optional[str] = None
    redirect_uri: Optional[str] = None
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
        "apks_built": user.apks_built or 0,
        "referral_code": user.referral_code,
        "referral_count": user.referral_count or 0,
        "referral_reward_days": user.referral_reward_days or 0,
        "has_claimed_referral": user.referred_by is not None,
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
    
    from app.services.referral_service import ensure_referral_code, apply_referral_code

    referral_input = (payload.referral_code or "").strip().upper()
    referrer_exists = None
    if referral_input:
        referrer_exists = db.query(User).filter(User.referral_code == referral_input).first()
        if not referrer_exists:
            raise HTTPException(status_code=400, detail="Invalid referral code. Leave empty or enter a valid code.")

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

    ensure_referral_code(new_user, db, commit=True)
    message = "Account created successfully"
    if referral_input:
        res = apply_referral_code(new_user, referral_input, db)
        message = f"Account created! {res['message']}"

    return ApiResponse(
        message=message,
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
    user = db.query(User).filter((User.email == email) | (User.google_email == email)).first()
    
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
    user = db.query(User).filter((User.email == email) | (User.google_email == email)).first()
    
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


def _process_google_user(token_info: dict, db: Session) -> User:
    email = token_info.get("email")
    if not email:
        raise HTTPException(status_code=400, detail="Google token does not contain an email address")

    email = email.lower()
    name = token_info.get("name") or email.split("@")[0]
    picture = token_info.get("picture")

    user = db.query(User).filter(
        (User.email == email) | (User.google_email == email)
    ).first()

    from app.services.referral_service import ensure_referral_code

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

    ensure_referral_code(user, db, commit=True)
    return user


def _resolve_google_redirect_uri(request: Request) -> str:
    forwarded_proto = request.headers.get("x-forwarded-proto")
    forwarded_host = request.headers.get("x-forwarded-host") or request.headers.get("host")
    if forwarded_host:
        proto = forwarded_proto or ("https" if "railway.app" in forwarded_host or "vercel.app" in forwarded_host else request.url.scheme)
        return f"{proto}://{forwarded_host}/api/v1/auth/google/callback"
    return "https://api-server-production-61044307.up.railway.app/api/v1/auth/google/callback"


def _verify_google_id_token(raw_token: str) -> dict:
    from google.oauth2 import id_token as google_id_token
    from google.auth.transport import requests as google_requests

    candidate_audiences = []
    for cid in [
        settings.GOOGLE_CLIENT_ID,
        "581388901609-81oj20ejjdrgsl0vlm5r156ob67c9j6p.apps.googleusercontent.com",
        "214494117668-rqbftvn1moajfa1u57pikrhrmov7s406.apps.googleusercontent.com",
    ]:
        if cid and cid not in candidate_audiences:
            candidate_audiences.append(cid)

    last_error = None
    for aud in candidate_audiences:
        try:
            return google_id_token.verify_oauth2_token(
                raw_token,
                google_requests.Request(),
                aud,
            )
        except Exception as exc:
            last_error = exc
    raise last_error or ValueError("Invalid Google ID Token")


@router.get("/google/callback", response_class=HTMLResponse)
async def google_oauth_callback(
    request: Request,
    code: Optional[str] = None,
    state: Optional[str] = None,
    error: Optional[str] = None,
    error_description: Optional[str] = None,
    db: Session = Depends(get_db)
):
    """
    Google OAuth 2.0 Web Callback endpoint.
    Google redirects the user's browser here after authentication.
    Exchanges code for id_token with Google using client_secret and redirects back to the Android app.
    """
    import httpx
    from urllib.parse import urlencode

    deep_link_query: dict[str, str] = {}

    if error:
        deep_link_query["error"] = error
        if error_description:
            deep_link_query["error_description"] = error_description
        if state:
            deep_link_query["state"] = state
    elif code:
        # Server-side token exchange with Google using client_secret
        try:
            redirect_uri = _resolve_google_redirect_uri(request)
            token_data = {
                "client_id": settings.GOOGLE_CLIENT_ID,
                "code": code,
                "grant_type": "authorization_code",
                "redirect_uri": redirect_uri,
            }
            if settings.GOOGLE_CLIENT_SECRET:
                token_data["client_secret"] = settings.GOOGLE_CLIENT_SECRET
            async with httpx.AsyncClient(timeout=15.0) as client:
                resp = await client.post("https://oauth2.googleapis.com/token", data=token_data)

            if resp.status_code == 200:
                resp_json = resp.json()
                raw_id_token = resp_json.get("id_token")
                if raw_id_token:
                    try:
                        token_info = _verify_google_id_token(raw_id_token)
                        user = _process_google_user(token_info, db)
                        tokens = make_tokens_dict(user)
                        deep_link_query["id_token"] = raw_id_token
                        deep_link_query["access_token"] = tokens["access_token"]
                    except Exception:
                        deep_link_query["id_token"] = raw_id_token
                else:
                    deep_link_query["code"] = code
            else:
                deep_link_query["code"] = code
        except Exception:
            deep_link_query["code"] = code

        if state:
            deep_link_query["state"] = state

    query_params = urlencode(deep_link_query) if deep_link_query else str(request.url.query)
    deep_link = f"com.creativemind.webtoapp://oauth2callback?{query_params}"
    deep_link_alt = f"com.webtoapp://oauth2callback?{query_params}"

    html_content = f"""<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Connecting to WebToApp...</title>
    <style>
        * {{
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
        }}
        body {{
            background-color: #0b0f19;
            color: #f1f5f9;
            display: flex;
            align-items: center;
            justify-content: center;
            min-height: 100vh;
            padding: 24px;
        }}
        .card {{
            background: #111827;
            border: 1px solid #1f2937;
            border-radius: 24px;
            padding: 40px 28px;
            max-width: 420px;
            width: 100%;
            text-align: center;
            box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
        }}
        .spinner {{
            width: 52px;
            height: 52px;
            border: 4px solid #1f2937;
            border-top: 4px solid #3b82f6;
            border-right: 4px solid #8b5cf6;
            border-radius: 50%;
            animation: spin 1s cubic-bezier(0.55, 0.15, 0.45, 0.85) infinite;
            margin: 0 auto 24px;
        }}
        @keyframes spin {{
            0% {{ transform: rotate(0deg); }}
            100% {{ transform: rotate(360deg); }}
        }}
        h1 {{
            font-size: 20px;
            font-weight: 700;
            margin-bottom: 8px;
            color: #ffffff;
            letter-spacing: -0.02em;
        }}
        p {{
            font-size: 14px;
            color: #9ca3af;
            line-height: 1.6;
            margin-bottom: 28px;
        }}
        .btn {{
            display: inline-block;
            width: 100%;
            background: linear-gradient(135deg, #3b82f6 0%, #6366f1 100%);
            color: #ffffff;
            text-decoration: none;
            font-weight: 600;
            font-size: 15px;
            padding: 14px 20px;
            border-radius: 14px;
            box-shadow: 0 4px 14px rgba(59, 130, 246, 0.4);
            transition: transform 0.15s ease, opacity 0.15s ease;
        }}
        .btn:active {{
            transform: scale(0.98);
            opacity: 0.9;
        }}
        .footer-note {{
            margin-top: 20px;
            font-size: 12px;
            color: #6b7280;
        }}
    </style>
</head>
<body>
    <div class="card">
        <div class="spinner"></div>
        <h1>Completing Sign-In</h1>
        <p>Connecting your Google account. You will be redirected back to the WebToApp app automatically...</p>
        <a id="redirect-btn" class="btn" href="{deep_link}">Open WebToApp</a>
        <div class="footer-note">If the app doesn't open automatically, tap the button above.</div>
    </div>

    <script>
        (function() {{
            var search = window.location.search || "";
            var targetScheme1 = "{deep_link}";
            var targetScheme2 = "{deep_link_alt}";
            
            var btn = document.getElementById("redirect-btn");
            if (btn) {{
                btn.href = targetScheme1;
            }}

            // Attempt redirect immediately
            try {{
                window.location.replace(targetScheme1);
            }} catch(e) {{
                window.location.href = targetScheme1;
            }}

            // Fallback timeout in case primary scheme is blocked
            setTimeout(function() {{
                try {{
                    window.location.href = targetScheme1;
                }} catch(e) {{}}
            }}, 600);
        }})();
    </script>
</body>
</html>"""
    return HTMLResponse(content=html_content)


@router.post("/google", response_model=ApiResponse)
def google_login(payload: GoogleLoginRequest, db: Session = Depends(get_db)):
    """
    Google OAuth 2.0 Login / Register with ID Token.
    """
    try:
        token_info = _verify_google_id_token(payload.id_token)
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Invalid Google ID Token: {str(e)}"
        )

    user = _process_google_user(token_info, db)

    return ApiResponse(
        message="Google login successful",
        data={
            "user": user_to_dict(user),
            "tokens": make_tokens_dict(user),
            "id_token": payload.id_token
        }
    )


@router.post("/google/exchange-code", response_model=ApiResponse)
async def exchange_google_code(payload: GoogleExchangeRequest, db: Session = Depends(get_db)):
    """
    Exchange Google OAuth authorization code for tokens and log user in.
    Supports PKCE code_verifier and server client_secret.
    """
    import httpx

    redirect_uri = payload.redirect_uri or "https://api-server-production-61044307.up.railway.app/api/v1/auth/google/callback"

    if not settings.GOOGLE_CLIENT_SECRET:
        raise HTTPException(
            status_code=503,
            detail="Google OAuth server client secret is not configured (set GOOGLE_CLIENT_SECRET on backend)"
        )

    token_data = {
        "client_id": settings.GOOGLE_CLIENT_ID,
        "client_secret": settings.GOOGLE_CLIENT_SECRET,
        "code": payload.code,
        "grant_type": "authorization_code",
        "redirect_uri": redirect_uri,
    }
    if payload.code_verifier:
        token_data["code_verifier"] = payload.code_verifier

    async with httpx.AsyncClient(timeout=15.0) as client:
        resp = await client.post("https://oauth2.googleapis.com/token", data=token_data)

    if resp.status_code != 200:
        raise HTTPException(
            status_code=400,
            detail=f"Google token exchange failed: {resp.text}"
        )

    resp_json = resp.json()
    raw_id_token = resp_json.get("id_token")
    if not raw_id_token:
        raise HTTPException(status_code=400, detail="No id_token received from Google")

    try:
        token_info = _verify_google_id_token(raw_id_token)
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Invalid Google ID Token: {str(e)}"
        )

    user = _process_google_user(token_info, db)

    return ApiResponse(
        message="Google login successful",
        data={
            "user": user_to_dict(user),
            "tokens": make_tokens_dict(user),
            "id_token": raw_id_token
        }
    )

