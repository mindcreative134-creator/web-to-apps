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
        admin = db.query(User).filter(User.email == "admin@example.com").first()
        if not admin:
            print("Creating default admin user...")
            new_admin = User(
                email="admin@example.com",
                username="admin",
                password_hash=get_password_hash("admin123"),
                is_admin=True,
                is_pro=True
            )
            db.add(new_admin)
            db.commit()
            print("Default admin created successfully.")
    except Exception as e:
        print(f"Error creating default admin: {e}")
    finally:
        db.close()

# Run seeding
create_default_admin()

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
    origins = ["*"]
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

# Include routers
app.include_router(auth_router, prefix="/api/v1")
app.include_router(user_router, prefix="/api/v1")
app.include_router(client_router, prefix="/api/v1")
app.include_router(admin_router, prefix="/api/v1")
app.include_router(projects_router, prefix="/api/v1")
app.include_router(sdk_router, prefix="/api/v1")

if __name__ == "__main__":
    import uvicorn
    port = int(os.getenv("PORT", 8000))
    uvicorn.run(app, host="0.0.0.0", port=port)

