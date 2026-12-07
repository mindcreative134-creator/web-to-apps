import os
import logging
from dotenv import load_dotenv
from sqlalchemy import create_engine, inspect, text
from sqlalchemy.ext.declarative import declarative_base
from sqlalchemy.orm import sessionmaker

# Load environment variables
load_dotenv()

logger = logging.getLogger(__name__)

# Use environment variable for production (e.g., Render Postgres), fallback to local SQLite
SQLALCHEMY_DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./webtoapp.db")

# Fix for Render/Heroku/Supabase Postgres URLs and ensure psycopg2 driver is selected
if SQLALCHEMY_DATABASE_URL.startswith("postgres://"):
    SQLALCHEMY_DATABASE_URL = SQLALCHEMY_DATABASE_URL.replace("postgres://", "postgresql+psycopg2://", 1)
elif SQLALCHEMY_DATABASE_URL.startswith("postgresql://"):
    SQLALCHEMY_DATABASE_URL = SQLALCHEMY_DATABASE_URL.replace("postgresql://", "postgresql+psycopg2://", 1)

def _create_db_engine(url: str):
    return create_engine(
        url,
        connect_args={"check_same_thread": False} if url.startswith("sqlite") else {},
        pool_pre_ping=True
    )

engine = _create_db_engine(SQLALCHEMY_DATABASE_URL)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()

def _run_safe_migrations(target_engine):
    """Ensure new columns exist on already-provisioned SQLite/PostgreSQL databases."""
    migrations = {
        "users": [
            ("referral_code", "ALTER TABLE users ADD COLUMN referral_code VARCHAR(32)"),
            ("referred_by", "ALTER TABLE users ADD COLUMN referred_by INTEGER"),
            ("referral_count", "ALTER TABLE users ADD COLUMN referral_count INTEGER DEFAULT 0"),
            ("referral_reward_days", "ALTER TABLE users ADD COLUMN referral_reward_days INTEGER DEFAULT 0"),
            ("fcm_token", "ALTER TABLE users ADD COLUMN fcm_token VARCHAR(500)"),
        ],
        "push_history": [
            ("push_type", "ALTER TABLE push_history ADD COLUMN push_type VARCHAR(50) DEFAULT 'info'"),
            ("target_group", "ALTER TABLE push_history ADD COLUMN target_group VARCHAR(50) DEFAULT 'all'"),
            ("delivered_count", "ALTER TABLE push_history ADD COLUMN delivered_count INTEGER DEFAULT 0"),
            ("fcm_message_id", "ALTER TABLE push_history ADD COLUMN fcm_message_id VARCHAR(200)"),
        ],
        "store_modules": [
            ("team_id", "ALTER TABLE store_modules ADD COLUMN team_id INTEGER"),
            ("is_verified", "ALTER TABLE store_modules ADD COLUMN is_verified BOOLEAN DEFAULT FALSE"),
            ("share_code", "ALTER TABLE store_modules ADD COLUMN share_code TEXT"),
            ("contact_phone", "ALTER TABLE store_modules ADD COLUMN contact_phone VARCHAR(50)"),
            ("group_chat_url", "ALTER TABLE store_modules ADD COLUMN group_chat_url VARCHAR(500)"),
        ],
        "module_comments": [
            ("parent_id", "ALTER TABLE module_comments ADD COLUMN parent_id INTEGER"),
            ("rating", "ALTER TABLE module_comments ADD COLUMN rating INTEGER"),
            ("device_model", "ALTER TABLE module_comments ADD COLUMN device_model VARCHAR(120)"),
            ("ip_address", "ALTER TABLE module_comments ADD COLUMN ip_address VARCHAR(64)"),
            ("updated_at", "ALTER TABLE module_comments ADD COLUMN updated_at TIMESTAMP"),
        ],
        "notifications": [
            ("type", "ALTER TABLE notifications ADD COLUMN type VARCHAR(50) DEFAULT 'system'"),
            ("ref_type", "ALTER TABLE notifications ADD COLUMN ref_type VARCHAR(50)"),
            ("ref_id", "ALTER TABLE notifications ADD COLUMN ref_id INTEGER"),
            ("actor_id", "ALTER TABLE notifications ADD COLUMN actor_id INTEGER"),
        ],
    }
    try:
        inspector = inspect(target_engine)
        table_names = set(inspector.get_table_names())
        for table, cols in migrations.items():
            if table not in table_names:
                continue
            existing_cols = {col["name"] for col in inspector.get_columns(table)}
            for col_name, stmt in cols:
                if col_name not in existing_cols:
                    try:
                        with target_engine.begin() as conn:
                            conn.execute(text(stmt))
                    except Exception as exc:
                        logger.warning("Skipped migration %s.%s: %s", table, col_name, exc)
            if table == "users" and "referral_code" not in existing_cols:
                try:
                    with target_engine.begin() as conn:
                        conn.execute(text("CREATE UNIQUE INDEX IF NOT EXISTS ix_users_referral_code ON users (referral_code)"))
                except Exception:
                    pass
    except Exception as e:
        logger.warning("Safe migration check skipped: %s", e)


def _import_all_models():
    import app.models.user  # noqa: F401
    import app.models.announcement  # noqa: F401
    import app.models.app_version  # noqa: F401
    import app.models.remote_config  # noqa: F401
    import app.models.activation_code  # noqa: F401
    import app.models.project  # noqa: F401
    import app.models.audit_log  # noqa: F401
    import app.models.credential  # noqa: F401
    import app.models.module_store  # noqa: F401
    import app.models.notification  # noqa: F401
    import app.models.report  # noqa: F401
    import app.models.community  # noqa: F401


def init_db():
    global engine, SessionLocal
    _import_all_models()
    try:
        url_display = engine.url.render_as_string(hide_password=True)
        print(f"Connecting to database: {url_display}")
        Base.metadata.create_all(bind=engine)
        _run_safe_migrations(engine)
        print("Database tables initialized successfully.")
    except Exception as e:
        print(f"ERROR connecting to database ({e}).")
        if not SQLALCHEMY_DATABASE_URL.startswith("sqlite"):
            print("Falling back to local SQLite database (sqlite:///./webtoapp.db)...")
            fallback_url = "sqlite:///./webtoapp.db"
            engine = _create_db_engine(fallback_url)
            SessionLocal.configure(bind=engine)
            Base.metadata.create_all(bind=engine)
            _run_safe_migrations(engine)
            print("Fallback SQLite database initialized successfully.")

def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
