from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from app.routers.admin import router as admin_router
from app.routers.auth import router as auth_router
from app.database import engine, Base, SessionLocal, init_db
from app.models.user import User
from app.utils.password_crypto import get_password_hash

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

app = FastAPI(title="WebToApp API", version="1.0.0")

import os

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

# Root endpoint (handles both GET and HEAD health checks)
@app.api_route("/", methods=["GET", "HEAD"])
def read_root():
    return {"message": "Welcome to WebToApp API"}

# API v1 Level Success Message
@app.api_route("/api/v1", methods=["GET", "HEAD"])
def api_v1_root():
    return {
        "status": "success",
        "message": "WebToApp API v1 is live",
        "docs": "/docs"
    }

from app.routers.projects import router as projects_router
from app.routers.sdk import router as sdk_router

# Include routers
app.include_router(auth_router, prefix="/api/v1")
app.include_router(admin_router, prefix="/api/v1")
app.include_router(projects_router, prefix="/api/v1")
app.include_router(sdk_router, prefix="/api/v1")

if __name__ == "__main__":
    import uvicorn
    port = int(os.getenv("PORT", 8000))
    uvicorn.run(app, host="0.0.0.0", port=port)
