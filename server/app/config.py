import os
from dotenv import load_dotenv
from pydantic_settings import BaseSettings

# Load environment variables from .env file
load_dotenv()


class Settings(BaseSettings):
    PROJECT_NAME: str = "WebToApp API"
    SECRET_KEY: str = os.getenv("SECRET_KEY", "wTa9Kx2mPqR7vNcL4sYeHjB3uFgDiZ8oEbAXnMtC6pQhJy5WlV1rKdSzU0OGfI")
    ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = int(os.getenv("ACCESS_TOKEN_EXPIRE_MINUTES", "10080"))  # 7 days
    
    # Database
    DATABASE_URL: str = os.getenv("DATABASE_URL", "sqlite:///./webtoapp.db")
    
    # Google OAuth (Set via Railway Dashboard Environment variables)
    GOOGLE_CLIENT_ID: str = os.getenv(
        "GOOGLE_CLIENT_ID",
        "581388901609-81oj20ejjdrgsl0vlm5r156ob67c9j6p.apps.googleusercontent.com",
    )
    GOOGLE_CLIENT_SECRET: str = os.getenv("GOOGLE_CLIENT_SECRET", "")
    
    # SMTP Email (Set via Render Dashboard Environment variables)
    SMTP_HOST: str = os.getenv("SMTP_HOST", "smtp.gmail.com")
    SMTP_PORT: int = int(os.getenv("SMTP_PORT", "587"))
    SMTP_USER: str = os.getenv("SMTP_USER", "")
    SMTP_PASSWORD: str = os.getenv("SMTP_PASSWORD", "")
    
    class Config:
        case_sensitive = True
        extra = "ignore"


def get_settings() -> Settings:
    return Settings()
