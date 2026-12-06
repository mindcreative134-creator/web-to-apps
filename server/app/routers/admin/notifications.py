"""Admin: Push notifications and in-app messaging."""
import logging
from typing import Optional
from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.database import get_db
from app.dependencies import get_current_admin
from app.models.user import User
from app.schemas.common import ApiResponse
from app.routers.admin.helpers import audit

logger = logging.getLogger(__name__)
router = APIRouter()


class GlobalPushRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=200)
    body: Optional[str] = Field(None, min_length=1, max_length=1000)
    content: Optional[str] = Field(None, min_length=1, max_length=1000)
    topic: Optional[str] = Field(None, description="FCM topic to send to")
    target: Optional[str] = Field(None, description="Admin UI target alias")
    type: Optional[str] = Field("info", description="Notification type label")
    data: dict = Field(default_factory=dict, description="Optional data payload")


class UserPushRequest(BaseModel):
    user_id: int
    title: str = Field(..., min_length=1, max_length=200)
    body: str = Field(..., min_length=1, max_length=1000)


@router.post("/push/global", response_model=ApiResponse)
async def send_global_push(
    req: GlobalPushRequest,
    admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    """Send a push notification to ALL users via FCM topic."""
    msg_body = (req.body or req.content or "").strip()
    if not msg_body:
        raise HTTPException(422, "Notification body is required")
    topic = req.topic or (f"tier_{req.target}" if req.target and req.target != "all" else "all_users")

    try:
        from app.models.notification import Notification, PushHistory

        fcm_result = None
        try:
            from app.services.fcm_service import fcm_service
            if fcm_service.is_available:
                fcm_result = await fcm_service.send_to_topic(
                    topic=topic, title=req.title,
                    body=msg_body, data={**req.data, "type": req.type or "global_push"},
                )
        except Exception as fcm_err:
            logger.warning("FCM broadcast skipped: %s", fcm_err)

        user_query = db.query(User.id).filter(User.is_active == True)
        if req.target == "pro":
            user_query = user_query.filter(User.is_pro == True)
        elif req.target == "ultra":
            user_query = user_query.filter(User.pro_plan.in_(["ultra_monthly", "ultra_yearly", "ultra_lifetime"]))
        elif req.target == "free":
            user_query = user_query.filter(User.is_pro == False)

        recipient_ids = [row[0] for row in user_query.limit(2000).all()]
        for uid in recipient_ids:
            db.add(Notification(
                user_id=uid,
                type=req.type or "system",
                title=req.title,
                content=msg_body,
                actor_id=admin.id,
            ))

        db.add(PushHistory(
            target_id=None,
            title=req.title,
            body=msg_body,
            status="sent",
        ))

        audit(db, admin.id, "global_push", details={
            "title": req.title, "topic": topic, "message_id": fcm_result, "in_app_count": len(recipient_ids),
        })
        db.commit()

        return ApiResponse(
            message=f"Notification delivered to {len(recipient_ids)} active users",
            data={"message_id": fcm_result or "in_app", "topic": topic, "delivered_count": len(recipient_ids)},
        )

    except HTTPException:
        raise
    except Exception as e:
        logger.error("Global push failed: %s", e, exc_info=True)
        raise HTTPException(500, f"Push failed: {str(e)}")


@router.post("/push/user", response_model=ApiResponse)
def send_user_notification(
    req: UserPushRequest,
    admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    """Send an in-app notification to a specific user."""
    target = db.query(User).filter(User.id == req.user_id, User.is_active == True).first()
    if not target:
        raise HTTPException(404, "User not found")

    from app.models.notification import Notification
    db.add(Notification(
        user_id=req.user_id, type="system",
        title=req.title, content=req.body, actor_id=admin.id,
    ))
    audit(db, admin.id, "send_notification", "user", req.user_id,
          details={"title": req.title})
    db.commit()
    return ApiResponse(message=f"Notification sent to user {target.username}")


@router.get("/push/history", response_model=ApiResponse)
def get_push_history(
    page: int = Query(1, ge=1),
    page_size: Optional[int] = Query(None, ge=1, le=100),
    size: Optional[int] = Query(None, ge=1, le=100),
    db: Session = Depends(get_db),
    admin: User = Depends(get_current_admin)
):
    from app.models.notification import PushHistory
    limit_val = page_size or size or 20
    total = db.query(PushHistory).count()
    history = db.query(PushHistory).order_by(PushHistory.created_at.desc())\
                .offset((page - 1) * limit_val).limit(limit_val).all()
    
    items = [
        {
            "id": h.id,
            "target_id": h.target_id,
            "title": h.title,
            "body": h.body,
            "status": h.status,
            "type": "info",
            "target": "all",
            "delivered_count": 1 if h.status == "sent" else 0,
            "created_at": h.created_at.isoformat() if h.created_at else None,
        }
        for h in history
    ]
    return ApiResponse(data=items, meta={"total": total})


@router.get("/push/stats", response_model=ApiResponse)
def get_push_stats(db: Session = Depends(get_db), admin: User = Depends(get_current_admin)):
    from app.models.notification import PushHistory
    total = db.query(PushHistory).count()
    sent = db.query(PushHistory).filter(PushHistory.status == "sent").count()
    failed = db.query(PushHistory).filter(PushHistory.status == "failed").count()
    return ApiResponse(data={
        "total": total,
        "sent": sent,
        "failed": failed,
        "success_rate": round(sent / total * 100, 1) if total > 0 else 0
    })
