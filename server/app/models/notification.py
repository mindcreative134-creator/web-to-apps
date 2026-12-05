from sqlalchemy import Column, Integer, String, Text, DateTime, ForeignKey, Boolean, func
from sqlalchemy.orm import relationship
from app.database import Base

class Notification(Base):
    __tablename__ = "notifications"
    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"))
    type = Column(String(50), default="system")
    title = Column(String(200))
    content = Column(Text)
    ref_type = Column(String(50), nullable=True)
    ref_id = Column(Integer, nullable=True)
    actor_id = Column(Integer, nullable=True)
    is_read = Column(Boolean, default=False)
    created_at = Column(DateTime, default=func.now())

class PushHistory(Base):
    __tablename__ = "push_history"
    id = Column(Integer, primary_key=True, autoincrement=True)
    target_id = Column(Integer, ForeignKey("users.id"))
    title = Column(String(200))
    body = Column(Text)
    status = Column(String(50)) # sent, failed
    created_at = Column(DateTime, default=func.now())
