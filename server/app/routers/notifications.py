"""In-app notifications router (/api/v1/notifications/*)."""
from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import desc
from sqlalchemy.orm import Session

from app.database import get_db
from app.dependencies import get_current_user
from app.models.notification import Notification
from app.models.user import User
from app.schemas.common import ApiResponse

router = APIRouter(prefix="/notifications", tags=["Notifications"])


@router.get("", response_model=ApiResponse)
def list_notifications(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    unread_only: bool = Query(False),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    base_q = db.query(Notification).filter(Notification.user_id == current_user.id)
    unread_count = base_q.filter(Notification.is_read == False).count()
    query = base_q.filter(Notification.is_read == False) if unread_only else base_q
    items = (
        query.order_by(desc(Notification.created_at))
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    return ApiResponse(data={
        "unread_count": unread_count,
        "notifications": [
            {
                k: v
                for k, v in {
                    "id": n.id,
                    "type": getattr(n, "type", None) or "system",
                    "title": n.title,
                    "content": n.content,
                    "ref_type": getattr(n, "ref_type", None),
                    "ref_id": getattr(n, "ref_id", None),
                    "actor_id": getattr(n, "actor_id", None),
                    "is_read": bool(n.is_read),
                    "created_at": n.created_at.isoformat() if n.created_at else None,
                }.items()
                if v is not None
            }
            for n in items
        ],
    })


@router.get("/unread-count", response_model=ApiResponse)
def unread_count(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    count = (
        db.query(Notification)
        .filter(Notification.user_id == current_user.id, Notification.is_read == False)
        .count()
    )
    return ApiResponse(data={"unread_count": count})


@router.post("/read/{notification_id}", response_model=ApiResponse)
def mark_notification_read(
    notification_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    item = (
        db.query(Notification)
        .filter(Notification.id == notification_id, Notification.user_id == current_user.id)
        .first()
    )
    if not item:
        raise HTTPException(status_code=404, detail="Notification not found")
    item.is_read = True
    db.commit()
    return ApiResponse(message="Marked as read")


@router.post("/read-all", response_model=ApiResponse)
def mark_all_notifications_read(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    (
        db.query(Notification)
        .filter(Notification.user_id == current_user.id, Notification.is_read == False)
        .update({"is_read": True}, synchronize_session=False)
    )
    db.commit()
    return ApiResponse(message="All notifications marked as read")
