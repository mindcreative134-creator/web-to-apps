"""Public client API: App Store endpoints for publishing, browsing, reviewing and downloading apps."""
import json
import logging
from typing import List, Optional
from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session, joinedload
from sqlalchemy import desc, func, or_

from app.database import get_db
from app.dependencies import get_current_user, get_optional_current_user
from app.models.user import User
from app.models.module_store import StoreModule, ModuleComment
from app.schemas.common import ApiResponse

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/app-store", tags=["Client App Store"])


# ── Request / Response Schemas ──

class PublishAppRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    description: Optional[str] = None
    category: str = Field(default="tools")
    version_name: str = Field(default="1.0.0")
    version_code: int = Field(default=1)
    package_name: Optional[str] = None
    icon: Optional[str] = None
    tags: Optional[str] = None
    screenshots: Optional[List[str]] = Field(default_factory=list)
    video_url: Optional[str] = None
    apk_url_github: Optional[str] = None
    apk_url_gitee: Optional[str] = None
    contact_email: Optional[str] = None
    contact_phone: Optional[str] = None
    group_chat_url: Optional[str] = None
    website_url: Optional[str] = None
    privacy_policy_url: Optional[str] = None


class ReviewCreateRequest(BaseModel):
    rating: float = Field(..., ge=1.0, le=5.0)
    content: Optional[str] = Field(None, min_length=1, max_length=1000)
    comment: Optional[str] = Field(None, min_length=1, max_length=1000)
    device_model: Optional[str] = None


def _format_store_app(item: StoreModule) -> dict:
    """Format StoreModule model into expected AppStoreItem dictionary for mobile client."""
    screenshot_list = []
    if item.screenshots:
        try:
            parsed = json.loads(item.screenshots)
            if isinstance(parsed, list):
                screenshot_list = parsed
            else:
                screenshot_list = [str(parsed)]
        except Exception:
            screenshot_list = [s.strip() for s in item.screenshots.split(",") if s.strip()]

    tag_list = []
    if item.tags:
        tag_list = [t.strip() for t in item.tags.split(",") if t.strip()]

    author_name = "Developer"
    if item.author:
        author_name = item.author.username or item.author.email.split("@")[0]

    return {
        "id": item.id,
        "name": item.name,
        "icon": item.icon,
        "category": item.category or "tools",
        "tags": tag_list,
        "version_name": item.version_name or "1.0.0",
        "version_code": item.version_code or 1,
        "package_name": item.package_name,
        "downloads": item.downloads or 0,
        "rating": float(item.rating or 5.0),
        "rating_count": item.rating_count or 1,
        "like_count": item.like_count or 0,
        "is_featured": bool(item.is_featured),
        "screenshots": screenshot_list,
        "author_name": author_name,
        "author_id": item.author_id or 0,
        "created_at": item.created_at.isoformat() if item.created_at else None,
        "description": item.description,
        "video_url": item.video_url,
        "apk_url_github": item.apk_url_github or item.storage_url_github,
        "apk_url_gitee": item.apk_url_gitee or item.storage_url_gitee,
        "contact_email": item.contact_email,
        "contact_phone": item.contact_phone,
        "group_chat_url": item.group_chat_url,
        "payment_qr_url": None,
        "website_url": item.website_url,
        "privacy_policy_url": item.privacy_policy_url,
    }


# ── Public App Store Endpoints ──

@router.get("/apps", response_model=ApiResponse)
def list_apps(
    category: Optional[str] = None,
    tag: Optional[str] = None,
    search: Optional[str] = None,
    sort: str = Query("latest", description="latest, popular, rating, downloads"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    size: Optional[int] = Query(None, ge=1, le=100),
    db: Session = Depends(get_db),
):
    effective_limit = size or limit
    """List published applications in community app store."""
    query = db.query(StoreModule).filter(
        StoreModule.module_type == "app",
        StoreModule.is_active == True,
    ).options(joinedload(StoreModule.author))

    if category and category != "all":
        query = query.filter(StoreModule.category == category)

    if tag:
        query = query.filter(StoreModule.tags.ilike(f"%{tag}%"))

    if search:
        s = f"%{search.strip()}%"
        query = query.filter(
            or_(
                StoreModule.name.ilike(s),
                StoreModule.description.ilike(s),
                StoreModule.package_name.ilike(s),
                StoreModule.tags.ilike(s),
            )
        )

    if sort == "popular" or sort == "downloads":
        query = query.order_by(desc(StoreModule.downloads))
    elif sort == "rating":
        query = query.order_by(desc(StoreModule.rating))
    else:
        query = query.order_by(desc(StoreModule.created_at))

    total = query.count()
    items = query.offset((page - 1) * effective_limit).limit(effective_limit).all()

    return ApiResponse(data={
        "apps": [_format_store_app(i) for i in items],
        "total": total,
        "page": page,
        "limit": effective_limit,
    })


@router.get("/apps/{app_id}", response_model=ApiResponse)
def get_app_details(
    app_id: int,
    db: Session = Depends(get_db),
):
    """Get single app details."""
    item = db.query(StoreModule).filter(
        StoreModule.id == app_id,
        StoreModule.module_type == "app",
    ).options(joinedload(StoreModule.author)).first()

    if not item:
        raise HTTPException(status_code=404, detail="App not found")

    # Increment view count
    item.view_count = (item.view_count or 0) + 1
    db.commit()

    return ApiResponse(data=_format_store_app(item))


@router.post("/apps", response_model=ApiResponse)
def publish_app(
    payload: PublishAppRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    """Publish an app from mobile client to community App Store."""
    screenshots_str = json.dumps(payload.screenshots) if payload.screenshots else None

    # Check if app with same package_name exists for this user (update instead of duplicate)
    existing = None
    if payload.package_name:
        existing = db.query(StoreModule).filter(
            StoreModule.package_name == payload.package_name,
            StoreModule.author_id == current_user.id,
            StoreModule.module_type == "app"
        ).first()

    if existing:
        existing.name = payload.name
        existing.description = payload.description
        existing.category = payload.category
        existing.version_name = payload.version_name
        existing.version_code = payload.version_code
        existing.icon = payload.icon
        existing.tags = payload.tags
        existing.screenshots = screenshots_str
        existing.video_url = payload.video_url
        existing.apk_url_github = payload.apk_url_github
        existing.apk_url_gitee = payload.apk_url_gitee
        existing.contact_email = payload.contact_email
        existing.contact_phone = payload.contact_phone
        existing.group_chat_url = payload.group_chat_url
        existing.website_url = payload.website_url
        existing.privacy_policy_url = payload.privacy_policy_url
        existing.updated_at = datetime.utcnow()
        db.commit()
        db.refresh(existing)
        return ApiResponse(data=_format_store_app(existing), message="App updated successfully")

    new_app = StoreModule(
        module_type="app",
        name=payload.name,
        description=payload.description,
        category=payload.category,
        version_name=payload.version_name,
        version_code=payload.version_code,
        package_name=payload.package_name,
        icon=payload.icon,
        tags=payload.tags,
        screenshots=screenshots_str,
        video_url=payload.video_url,
        apk_url_github=payload.apk_url_github,
        apk_url_gitee=payload.apk_url_gitee,
        contact_email=payload.contact_email,
        contact_phone=payload.contact_phone,
        group_chat_url=payload.group_chat_url,
        website_url=payload.website_url,
        privacy_policy_url=payload.privacy_policy_url,
        author_id=current_user.id,
        is_active=True,
        is_approved=True,  # Auto-approved for community publishing
        downloads=0,
        rating=5.0,
        rating_count=1,
        like_count=0
    )
    db.add(new_app)
    db.commit()
    db.refresh(new_app)

    return ApiResponse(data=_format_store_app(new_app), message="App published successfully")


@router.delete("/apps/{app_id}", response_model=ApiResponse)
def delete_app(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    """Delete an app published by the current user or admin."""
    query = db.query(StoreModule).filter(StoreModule.id == app_id)
    if not current_user.is_admin:
        query = query.filter(StoreModule.author_id == current_user.id)
    
    app_obj = query.first()
    if not app_obj:
        raise HTTPException(status_code=404, detail="App not found or permission denied")

    db.delete(app_obj)
    db.commit()
    return ApiResponse(message="App deleted successfully")


@router.get("/my-apps", response_model=ApiResponse)
def list_my_apps(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    """List all apps published by the logged-in user."""
    items = db.query(StoreModule).filter(
        StoreModule.author_id == current_user.id,
        StoreModule.module_type == "app",
    ).order_by(desc(StoreModule.created_at)).all()

    return ApiResponse(data={
        "apps": [_format_store_app(i) for i in items]
    })


@router.post("/apps/{app_id}/download", response_model=ApiResponse)
def record_app_download(
    app_id: int,
    db: Session = Depends(get_db),
):
    """Increment download counter and return download URL."""
    item = db.query(StoreModule).filter(StoreModule.id == app_id).first()
    if not item:
        raise HTTPException(status_code=404, detail="App not found")

    item.downloads = (item.downloads or 0) + 1
    db.commit()

    download_url = item.apk_url_github or item.apk_url_gitee or item.storage_url_github or ""
    return ApiResponse(data={
        "download_url": download_url,
        "apk_url_github": item.apk_url_github or item.storage_url_github or download_url,
        "apk_url_gitee": item.apk_url_gitee or item.storage_url_gitee or "",
        "downloads": item.downloads,
    })


@router.post("/apps/{app_id}/like", response_model=ApiResponse)
def toggle_app_like(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    """Like or unlike an app."""
    item = db.query(StoreModule).filter(StoreModule.id == app_id).first()
    if not item:
        raise HTTPException(status_code=404, detail="App not found")

    item.like_count = (item.like_count or 0) + 1
    db.commit()
    return ApiResponse(data={"liked": True, "like_count": item.like_count})


@router.get("/apps/{app_id}/like/status", response_model=ApiResponse)
def get_app_like_status(
    app_id: int,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    """Check like status for an app."""
    item = db.query(StoreModule).filter(StoreModule.id == app_id).first()
    if not item:
        raise HTTPException(status_code=404, detail="App not found")

    return ApiResponse(data={"liked": False, "like_count": item.like_count or 0})


@router.post("/apps/{app_id}/review", response_model=ApiResponse)
def submit_app_review(
    app_id: int,
    payload: ReviewCreateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    """Submit a rating & review comment for an app."""
    item = db.query(StoreModule).filter(StoreModule.id == app_id).first()
    if not item:
        raise HTTPException(status_code=404, detail="App not found")

    review_text = (payload.content or payload.comment or "").strip()
    if not review_text:
        raise HTTPException(status_code=422, detail="Review content cannot be empty")

    comment = ModuleComment(
        module_id=app_id,
        user_id=current_user.id,
        content=f"[{payload.rating}★] {review_text}"
    )
    db.add(comment)

    # Recalculate average rating
    curr_count = item.rating_count or 0
    curr_rating = item.rating or 5.0
    new_count = curr_count + 1
    new_avg = round(((curr_rating * curr_count) + payload.rating) / new_count, 1)
    
    item.rating = new_avg
    item.rating_count = new_count
    item.comment_count = (item.comment_count or 0) + 1
    db.commit()

    return ApiResponse(message="Review submitted successfully")


@router.get("/apps/{app_id}/reviews", response_model=ApiResponse)
def list_app_reviews(
    app_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    """List reviews for an app."""
    comments = db.query(ModuleComment).filter(
        ModuleComment.module_id == app_id
    ).order_by(desc(ModuleComment.created_at)).offset((page - 1) * size).limit(size).all()

    user_ids = {c.user_id for c in comments if c.user_id}
    users_map = {
        u.id: (u.username or u.email.split("@")[0])
        for u in db.query(User).filter(User.id.in_(user_ids)).all()
    } if user_ids else {}

    formatted = []
    for c in comments:
        user_name = users_map.get(c.user_id, "User")
        formatted.append({
            "id": c.id,
            "user_id": c.user_id,
            "user_name": user_name,
            "content": c.content,
            "created_at": c.created_at.isoformat() if c.created_at else None,
        })

    return ApiResponse(data={"reviews": formatted, "page": page, "size": size})


# ── App Owner Management Endpoints (Activation, Announcements, Updates, Analytics) ──

def _require_app_owner(db: Session, app_id: int, user: User) -> StoreModule:
    app_obj = db.query(StoreModule).filter(StoreModule.id == app_id).first()
    if not app_obj:
        raise HTTPException(status_code=404, detail="App not found")
    if app_obj.author_id != user.id and not user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    return app_obj


class CreateAppCodesRequest(BaseModel):
    codes: List[str]
    max_uses: int = 1


class UpdateActivationSettingsRequest(BaseModel):
    enabled: bool = False
    device_binding_enabled: bool = False
    max_devices_per_code: int = 1


class CreateAppAnnouncementRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=200)
    content: str = Field(..., min_length=1)
    type: str = "info"
    is_pinned: bool = False


class PushAppUpdateRequest(BaseModel):
    version_name: str
    version_code: int
    title: str = ""
    content: str = ""
    source_app_id: Optional[int] = None
    is_force_update: bool = False
    min_version_code: int = 0
    template_id: str = "simple"


@router.get("/apps/{app_id}/activation", response_model=ApiResponse)
def get_app_activation(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppActivationCode, StoreAppActivationConfig
    _require_app_owner(db, app_id, current_user)
    cfg = db.query(StoreAppActivationConfig).filter(StoreAppActivationConfig.app_id == app_id).first()
    codes = (
        db.query(StoreAppActivationCode)
        .filter(StoreAppActivationCode.app_id == app_id)
        .order_by(desc(StoreAppActivationCode.created_at))
        .all()
    )
    used_cnt = sum(1 for c in codes if c.is_used)
    return ApiResponse(data={
        "enabled": bool(cfg.enabled) if cfg else False,
        "device_binding_enabled": bool(cfg.device_binding_enabled) if cfg else False,
        "max_devices_per_code": cfg.max_devices_per_code if cfg else 1,
        "total_codes": len(codes),
        "used_codes": used_cnt,
        "codes": [
            {
                "id": c.id,
                "code": c.code,
                "is_used": bool(c.is_used),
                "used_by_device_id": c.used_by_device_id,
                "used_by_user_id": c.used_by_user_id,
                "used_at": c.used_at.isoformat() if c.used_at else None,
                "created_at": c.created_at.isoformat() if c.created_at else None,
                "expires_at": c.expires_at.isoformat() if c.expires_at else None,
                "max_uses": c.max_uses or 1,
                "current_uses": c.current_uses or 0,
            }
            for c in codes
        ],
    })


@router.post("/apps/{app_id}/activation/codes", response_model=ApiResponse)
def create_app_activation_codes(
    app_id: int,
    payload: CreateAppCodesRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppActivationCode
    _require_app_owner(db, app_id, current_user)
    created = []
    for raw in payload.codes:
        c = raw.strip()
        if not c:
            continue
        row = StoreAppActivationCode(app_id=app_id, code=c, max_uses=payload.max_uses)
        db.add(row)
        created.append(row)
    db.commit()
    for row in created:
        db.refresh(row)
    return ApiResponse(data=[{"id": r.id, "code": r.code} for r in created])


@router.delete("/apps/{app_id}/activation/codes/{code_id}", response_model=ApiResponse)
def delete_app_activation_code(
    app_id: int,
    code_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppActivationCode
    _require_app_owner(db, app_id, current_user)
    db.query(StoreAppActivationCode).filter(
        StoreAppActivationCode.id == code_id,
        StoreAppActivationCode.app_id == app_id,
    ).delete()
    db.commit()
    return ApiResponse(message="Code deleted")


@router.put("/apps/{app_id}/activation/settings", response_model=ApiResponse)
def update_app_activation_settings(
    app_id: int,
    payload: UpdateActivationSettingsRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppActivationConfig
    _require_app_owner(db, app_id, current_user)
    cfg = db.query(StoreAppActivationConfig).filter(StoreAppActivationConfig.app_id == app_id).first()
    if not cfg:
        cfg = StoreAppActivationConfig(app_id=app_id)
        db.add(cfg)
    cfg.enabled = payload.enabled
    cfg.device_binding_enabled = payload.device_binding_enabled
    cfg.max_devices_per_code = payload.max_devices_per_code
    db.commit()
    return ApiResponse(message="Activation settings updated")


@router.get("/apps/{app_id}/announcements", response_model=ApiResponse)
def list_store_app_announcements(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppAnnouncement
    _require_app_owner(db, app_id, current_user)
    items = (
        db.query(StoreAppAnnouncement)
        .filter(StoreAppAnnouncement.app_id == app_id)
        .order_by(desc(StoreAppAnnouncement.is_pinned), desc(StoreAppAnnouncement.created_at))
        .all()
    )
    return ApiResponse(data=[
        {
            "id": a.id,
            "title": a.title,
            "content": a.content,
            "type": a.type,
            "is_active": bool(a.is_active),
            "is_pinned": bool(a.is_pinned),
            "created_at": a.created_at.isoformat() if a.created_at else None,
            "expires_at": a.expires_at.isoformat() if a.expires_at else None,
            "view_count": a.view_count or 0,
        }
        for a in items
    ])


@router.post("/apps/{app_id}/announcements", response_model=ApiResponse)
def create_store_app_announcement(
    app_id: int,
    payload: CreateAppAnnouncementRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppAnnouncement
    _require_app_owner(db, app_id, current_user)
    ann = StoreAppAnnouncement(
        app_id=app_id,
        title=payload.title.strip(),
        content=payload.content.strip(),
        type=payload.type,
        is_pinned=payload.is_pinned,
    )
    db.add(ann)
    db.commit()
    db.refresh(ann)
    return ApiResponse(data={"id": ann.id, "title": ann.title, "content": ann.content})


@router.delete("/apps/{app_id}/announcements/{announcement_id}", response_model=ApiResponse)
def delete_store_app_announcement(
    app_id: int,
    announcement_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppAnnouncement
    _require_app_owner(db, app_id, current_user)
    db.query(StoreAppAnnouncement).filter(
        StoreAppAnnouncement.id == announcement_id,
        StoreAppAnnouncement.app_id == app_id,
    ).delete()
    db.commit()
    return ApiResponse(message="Announcement deleted")


@router.get("/apps/{app_id}/update-config", response_model=ApiResponse)
def get_store_app_update_config(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppUpdateConfig
    _require_app_owner(db, app_id, current_user)
    cfg = db.query(StoreAppUpdateConfig).filter(StoreAppUpdateConfig.app_id == app_id).first()
    if not cfg:
        return ApiResponse(data={
            "id": 0,
            "latest_version_name": "",
            "latest_version_code": 0,
            "update_title": "",
            "update_content": "",
            "apk_url": None,
            "is_force_update": False,
            "min_version_code": 0,
            "template_id": "simple",
            "is_active": False,
        })
    return ApiResponse(data={
        "id": cfg.id,
        "latest_version_name": cfg.latest_version_name,
        "latest_version_code": cfg.latest_version_code,
        "update_title": cfg.update_title,
        "update_content": cfg.update_content,
        "apk_url": cfg.apk_url,
        "is_force_update": bool(cfg.is_force_update),
        "min_version_code": cfg.min_version_code,
        "template_id": cfg.template_id,
        "is_active": bool(cfg.is_active),
    })


@router.post("/apps/{app_id}/update-config", response_model=ApiResponse)
def push_store_app_update_config(
    app_id: int,
    payload: PushAppUpdateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    from app.models.community import StoreAppUpdateConfig
    _require_app_owner(db, app_id, current_user)
    cfg = db.query(StoreAppUpdateConfig).filter(StoreAppUpdateConfig.app_id == app_id).first()
    if not cfg:
        cfg = StoreAppUpdateConfig(app_id=app_id)
        db.add(cfg)
    cfg.latest_version_name = payload.version_name
    cfg.latest_version_code = payload.version_code
    cfg.update_title = payload.title
    cfg.update_content = payload.content
    cfg.is_force_update = payload.is_force_update
    cfg.min_version_code = payload.min_version_code
    cfg.template_id = payload.template_id
    cfg.is_active = True
    db.commit()
    return ApiResponse(message="Update configuration saved")


@router.get("/apps/{app_id}/users", response_model=ApiResponse)
def get_store_app_users(
    app_id: int,
    page: int = Query(1, ge=1),
    limit: int = Query(50, ge=1, le=200),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _require_app_owner(db, app_id, current_user)
    return ApiResponse(data=[])


@router.get("/apps/{app_id}/users/geo", response_model=ApiResponse)
def get_store_app_users_geo(
    app_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _require_app_owner(db, app_id, current_user)
    return ApiResponse(data=[])
