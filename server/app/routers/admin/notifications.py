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
    """Send a push notification to ALL users via FCM topic + direct tokens + in-app inbox."""
    msg_body = (req.body or req.content or "").strip()
    if not msg_body:
        raise HTTPException(422, "Notification body is required")
    target_group = (req.target or "all").strip().lower() or "all"
    push_type = (req.type or "info").strip().lower() or "info"
    topic = req.topic or (f"tier_{target_group}" if target_group != "all" else "all_users")

    try:
        from app.models.notification import Notification, PushHistory
        from app.services.fcm_service import fcm_service

        fcm_available = fcm_service.is_available
        fcm_result = None
        if fcm_available:
            try:
                fcm_result = await fcm_service.send_to_topic(
                    topic=topic, title=req.title,
                    body=msg_body, data={**req.data, "type": push_type},
                )
            except Exception as fcm_err:
                logger.warning("FCM topic broadcast skipped: %s", fcm_err)

        user_query = db.query(User.id, User.fcm_token).filter(User.is_active == True)
        if target_group == "pro":
            user_query = user_query.filter(User.is_pro == True)
        elif target_group == "ultra":
            user_query = user_query.filter(User.pro_plan.in_(["ultra_monthly", "ultra_yearly", "ultra_lifetime"]))
        elif target_group == "free":
            user_query = user_query.filter(User.is_pro == False)

        recipients = user_query.limit(2000).all()
        recipient_ids = [row[0] for row in recipients]
        direct_tokens = [row[1] for row in recipients if row[1]]
        direct_fcm_sent = 0
        if fcm_available and direct_tokens:
            for tok in direct_tokens[:100]:
                try:
                    sent_id = await fcm_service.send_push(
                        token=tok,
                        title=req.title,
                        body=msg_body,
                        data={**req.data, "type": push_type},
                    )
                    if sent_id:
                        direct_fcm_sent += 1
                except Exception:
                    pass

        for uid in recipient_ids:
            db.add(Notification(
                user_id=uid,
                type=push_type,
                title=req.title,
                content=msg_body,
                actor_id=admin.id,
            ))

        db.add(PushHistory(
            target_id=None,
            title=req.title,
            body=msg_body,
            push_type=push_type,
            target_group=target_group,
            delivered_count=len(recipient_ids),
            fcm_message_id=fcm_result or (f"direct:{direct_fcm_sent}" if direct_fcm_sent else None),
            status="sent",
        ))

        audit(db, admin.id, "global_push", details={
            "title": req.title,
            "topic": topic,
            "type": push_type,
            "target": target_group,
            "fcm_configured": fcm_available,
            "message_id": fcm_result,
            "direct_fcm_sent": direct_fcm_sent,
            "in_app_count": len(recipient_ids),
        })
        db.commit()

        delivery_mode = "fcm_and_in_app" if (fcm_result or direct_fcm_sent > 0) else "in_app_sync"
        return ApiResponse(
            message=f"Notification delivered to {len(recipient_ids)} active users ({delivery_mode})",
            data={
                "message_id": fcm_result or "in_app",
                "topic": topic,
                "delivered_count": len(recipient_ids),
                "fcm_configured": fcm_available,
                "direct_fcm_sent": direct_fcm_sent,
                "delivery_mode": delivery_mode,
            },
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
    from app.services.fcm_service import fcm_service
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
            "type": getattr(h, "push_type", None) or "info",
            "target": getattr(h, "target_group", None) or "all",
            "delivered_count": getattr(h, "delivered_count", None) or (1 if h.status == "sent" else 0),
            "delivery_mode": "fcm_and_in_app" if getattr(h, "fcm_message_id", None) else "in_app_sync",
            "created_at": h.created_at.isoformat() if h.created_at else None,
        }
        for h in history
    ]
    return ApiResponse(data=items, meta={"total": total, "fcm_configured": fcm_service.is_available})


@router.get("/push/stats", response_model=ApiResponse)
def get_push_stats(db: Session = Depends(get_db), admin: User = Depends(get_current_admin)):
    from app.models.notification import PushHistory
    from app.services.fcm_service import fcm_service
    total = db.query(PushHistory).count()
    sent = db.query(PushHistory).filter(PushHistory.status == "sent").count()
    failed = db.query(PushHistory).filter(PushHistory.status == "failed").count()
    return ApiResponse(data={
        "total": total,
        "sent": sent,
        "failed": failed,
        "success_rate": round(sent / total * 100, 1) if total > 0 else 0,
        "fcm_configured": fcm_service.is_available,
    })
