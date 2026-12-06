import os
from dotenv import load_dotenv

# Load environment variables from .env
load_dotenv()

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from contextlib import asynccontextmanager
from app.routers.admin import router as admin_router
from app.routers.auth import router as auth_router
from app.database import engine, Base, SessionLocal, init_db
from app.models.user import User
from app.utils.password_crypto import get_password_hash
import asyncio
import httpx
import os
from datetime import datetime

# Initialize database tables safely
init_db()

def create_default_admin():
    db = SessionLocal()
    try:
        admin_email = os.getenv("ADMIN_EMAIL", "admin@dmin.com").strip().lower()
        admin_password = os.getenv("ADMIN_PASSWORD")
        default_hash = "$pbkdf2-sha256$29000$fA9hbC2FsNbam9OaM4Zwrg$be.mrUUfDvp/rBoNLxXzQjohT4kCMqkYlG/JW8o1Vy4"
        pw_hash = get_password_hash(admin_password) if admin_password else default_hash
        admin = db.query(User).filter(
            (User.email == admin_email) | (User.username == "@dmin.com")
        ).first()
        if not admin:
            print(f"Creating default admin user ({admin_email})...")
            new_admin = User(
                email=admin_email,
                username="@dmin.com",
                password_hash=pw_hash,
                is_admin=True,
                is_active=True,
                is_pro=True,
                pro_plan="pro_lifetime"
            )
            db.add(new_admin)
            db.commit()
            print("Default admin created successfully.")
        else:
            changed = False
            if admin.email != admin_email:
                admin.email = admin_email
                changed = True
            if not admin.is_admin:
                admin.is_admin = True
                changed = True
            if not admin.is_active:
                admin.is_active = True
                changed = True
            if not admin.is_pro:
                admin.is_pro = True
                changed = True
            if not admin.pro_plan or admin.pro_plan == "free":
                admin.pro_plan = "pro_lifetime"
                changed = True
            if changed:
                db.commit()
    except Exception as e:
        print(f"Error creating default admin: {e}")
    finally:
        db.close()

# Run seeding
create_default_admin()
from app.seed_modules import seed_official_store_modules
seed_official_store_modules()

# ──────────────────────────────────────────────
# 🔔 Keep-Alive: Render free tier sleep fix
# Server apne aap ko har 14 minute mein ping karta hai
# ──────────────────────────────────────────────
async def keep_alive_ping():
    """Render free tier pe server ko jagaye rakhne ke liye self-ping."""
    # Render apne aap RENDER_EXTERNAL_URL set karta hai
    server_url = os.getenv("RENDER_EXTERNAL_URL", "").rstrip("/")
    if not server_url:
        print("[KeepAlive] RENDER_EXTERNAL_URL not set — skipping keep-alive ping.")
        return

    ping_url = f"{server_url}/ping"
    interval_seconds = 14 * 60  # 14 minutes

    print(f"[KeepAlive] 🟢 Started — pinging {ping_url} every 14 minutes.")

    async with httpx.AsyncClient(timeout=30) as client:
        while True:
            await asyncio.sleep(interval_seconds)
            try:
                resp = await client.get(ping_url)
                now = datetime.utcnow().strftime("%Y-%m-%d %H:%M:%S")
                print(f"[KeepAlive] ✅ Ping OK ({resp.status_code}) at {now} UTC")
            except Exception as e:
                print(f"[KeepAlive] ⚠️ Ping failed: {e}")

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup: keep-alive task shuru karo
    task = asyncio.create_task(keep_alive_ping())
    yield
    # Shutdown: task band karo
    task.cancel()
    try:
        await task
    except asyncio.CancelledError:
        pass

# ──────────────────────────────────────────────

app = FastAPI(title="WebToApp API", version="1.0.0", lifespan=lifespan)

# CORS Configuration for Admin Panel / Web / Mobile communication
allowed_origins_env = os.getenv("ALLOWED_ORIGINS", "*")
if allowed_origins_env == "*":
    origins = []
    origin_regex = r"^https?://.*"
else:
    origins = [o.strip() for o in allowed_origins_env.split(",") if o.strip()]
    origin_regex = None

app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_origin_regex=origin_regex,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ── Endpoints ──────────────────────────────────

@app.api_route("/", methods=["GET", "HEAD"])
def read_root():
    return {"message": "Welcome to WebToApp API"}

@app.api_route("/ping", methods=["GET", "HEAD"])
def ping():
    """Keep-alive ping endpoint — Render sleep se bachata hai."""
    return {"status": "ok", "message": "pong", "time": datetime.utcnow().isoformat()}

@app.api_route("/health", methods=["GET", "HEAD"])
def health_check():
    """Health check endpoint."""
    return {
        "status": "healthy",
        "service": "WebToApp API",
        "version": "1.0.0",
        "time": datetime.utcnow().isoformat()
    }

from fastapi.responses import HTMLResponse

@app.get("/delete-account", response_class=HTMLResponse)
def delete_account_page():
    """
    Google Play Data Safety - Account Deletion Info Page.
    This page explains how users can request deletion of their account and data.
    """
    html = """
    <!DOCTYPE html>
    <html lang="en">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Delete Account – WebToApp</title>
        <style>
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body {
                font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                background: linear-gradient(135deg, #0f0c29, #302b63, #24243e);
                min-height: 100vh;
                display: flex;
                align-items: center;
                justify-content: center;
                padding: 24px;
                color: #fff;
            }
            .card {
                background: rgba(255,255,255,0.07);
                backdrop-filter: blur(20px);
                border: 1px solid rgba(255,255,255,0.15);
                border-radius: 20px;
                padding: 40px;
                max-width: 600px;
                width: 100%;
                box-shadow: 0 20px 60px rgba(0,0,0,0.4);
            }
            .logo { font-size: 28px; font-weight: 800; color: #a78bfa; margin-bottom: 8px; }
            .subtitle { color: #94a3b8; font-size: 14px; margin-bottom: 32px; }
            h1 { font-size: 22px; font-weight: 700; margin-bottom: 16px; color: #fff; }
            .warning-box {
                background: rgba(239,68,68,0.15);
                border: 1px solid rgba(239,68,68,0.4);
                border-radius: 12px;
                padding: 16px;
                margin-bottom: 28px;
                font-size: 14px;
                color: #fca5a5;
            }
            ol { padding-left: 20px; }
            ol li {
                margin-bottom: 12px;
                line-height: 1.7;
                color: #cbd5e1;
                font-size: 15px;
            }
            ol li strong { color: #a78bfa; }
            .data-list {
                background: rgba(255,255,255,0.05);
                border-radius: 12px;
                padding: 16px 20px;
                margin: 24px 0;
            }
            .data-list p { font-size: 13px; color: #94a3b8; margin-bottom: 10px; }
            .data-list ul { padding-left: 18px; }
            .data-list ul li { color: #cbd5e1; font-size: 14px; margin-bottom: 6px; }
            .contact-box {
                background: rgba(167,139,250,0.1);
                border: 1px solid rgba(167,139,250,0.3);
                border-radius: 12px;
                padding: 16px;
                margin-top: 24px;
                font-size: 14px;
                color: #c4b5fd;
            }
            .contact-box a { color: #a78bfa; }
        </style>
    </head>
    <body>
        <div class="card">
            <div class="logo">WebToApp</div>
            <div class="subtitle">Account & Data Management</div>

            <h1>🗑️ Delete Your Account</h1>

            <div class="warning-box">
                ⚠️ <strong>Warning:</strong> Deleting your account is permanent and cannot be undone.
                All your data will be removed within 30 days.
            </div>

            <p style="color:#94a3b8; margin-bottom:16px; font-size:14px;">
                To delete your WebToApp account and all associated data, follow these steps:
            </p>

            <ol>
                <li>Open the <strong>WebToApp</strong> app on your Android device.</li>
                <li>Tap the <strong>Profile</strong> icon in the bottom navigation bar.</li>
                <li>Scroll down and tap <strong>"Settings"</strong> or <strong>"Account Settings"</strong>.</li>
                <li>Tap <strong>"Delete Account"</strong> at the bottom of the page.</li>
                <li>Confirm your decision by entering your password and tapping <strong>"Delete My Account"</strong>.</li>
            </ol>

            <div class="data-list">
                <p><strong>Data that will be permanently deleted:</strong></p>
                <ul>
                    <li>Your profile (name, email, username)</li>
                    <li>All your app projects and configurations</li>
                    <li>Login history and activity logs</li>
                    <li>Pro subscription status</li>
                    <li>All associated device records</li>
                </ul>
                <p style="margin-top:12px;"><strong>Data retention:</strong> All data is fully deleted within <strong>30 days</strong> of account deletion request.</p>
            </div>

            <div class="contact-box">
                📧 Need help or want to submit a deletion request by email?<br>
                Contact us at <a href="mailto:mindcreative134@gmail.com">mindcreative134@gmail.com</a><br>
                with subject line: <strong>"Account Deletion Request"</strong>
            </div>
        </div>
    </body>
    </html>
    """
    return HTMLResponse(content=html, status_code=200)

@app.api_route("/api/v1", methods=["GET", "HEAD"])
def api_v1_root():
    return {
        "status": "success",
        "message": "WebToApp API v1 is live",
        "docs": "/docs"
    }

from app.routers.projects import router as projects_router
from app.routers.sdk import router as sdk_router
from app.routers.user import router as user_router
from app.routers.client import router as client_router
from app.routers.app_store import router as app_store_router
from app.routers.distill import router as distill_router
from app.routers.modules import router as modules_router
from app.routers.community import router as community_router
from app.routers.teams import router as teams_router
from app.routers.notifications import router as notifications_router
from app.routers.telemetry import router as telemetry_router

# Include routers
app.include_router(distill_router)
app.include_router(auth_router, prefix="/api/v1")
app.include_router(user_router, prefix="/api/v1")
app.include_router(client_router, prefix="/api/v1")
app.include_router(app_store_router, prefix="/api/v1")
app.include_router(modules_router, prefix="/api/v1")
app.include_router(community_router, prefix="/api/v1")
app.include_router(teams_router, prefix="/api/v1")
app.include_router(notifications_router, prefix="/api/v1")
app.include_router(telemetry_router, prefix="/api/v1")
app.include_router(admin_router, prefix="/api/v1")
app.include_router(projects_router, prefix="/api/v1")
app.include_router(sdk_router, prefix="/api/v1")

if __name__ == "__main__":
    import uvicorn
    port = int(os.getenv("PORT", 8000))
    uvicorn.run(app, host="0.0.0.0", port=port)

