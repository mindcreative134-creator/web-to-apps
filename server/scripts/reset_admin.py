import sys
import os

# Add parent directory to sys.path to allow imports from 'app'
sys.path.append(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from app.database import SessionLocal, engine, Base
from app.models.user import User
import app.models.activation_code
import app.models.project
import app.models.announcement
import app.models.app_version
import app.models.audit_log
import app.models.credential
import app.models.module_store
import app.models.notification
import app.models.remote_config
import app.models.report
from app.utils.password_crypto import get_password_hash

def reset_admin():
    print("Resetting administrator account...")
    db = SessionLocal()
    try:
        # Create tables if not exist
        Base.metadata.create_all(bind=engine)
        
        # Remove existing admin at this email to ensure fresh hash
        email = os.getenv("ADMIN_EMAIL", "admin@dmin.com")
        password = os.getenv("ADMIN_PASSWORD")
        default_hash = "$pbkdf2-sha256$29000$fA9hbC2FsNbam9OaM4Zwrg$be.mrUUfDvp/rBoNLxXzQjohT4kCMqkYlG/JW8o1Vy4"
        pw_hash = get_password_hash(password) if password else default_hash
        db.query(User).filter(User.email == email).delete()
        
        # Create fresh admin
        new_admin = User(
            email=email,
            username="@dmin.com",
            password_hash=pw_hash,
            is_admin=True,
            is_pro=True,
            is_active=True
        )
        db.add(new_admin)
        db.commit()
        print(f"SUCCESS: Administrator {email} (username: @dmin.com) reset successfully")
    except Exception as e:
        print(f"FAILED: {e}")
        db.rollback()
    finally:
        db.close()

if __name__ == "__main__":
    reset_admin()
