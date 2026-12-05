"""Extension Modules Store API (/api/v1/modules/*)."""
from datetime import datetime
from typing import Optional
import uuid

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from pydantic import BaseModel, Field
from sqlalchemy import asc, desc, or_
from sqlalchemy.orm import Session, joinedload

from app.database import get_db
from app.dependencies import get_current_user, get_optional_current_user
from app.models.community import ModuleLike
from app.models.module_store import ModuleComment, StoreModule
from app.models.report import ModuleReport
from app.models.user import User
from app.schemas.common import ApiResponse
from app.utils.formatters import author_display_name, format_store_module

router = APIRouter(prefix="/modules", tags=["Modules Store"])


class PublishModuleRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    description: Optional[str] = None
    icon: Optional[str] = None
    category: Optional[str] = "utility"
    tags: Optional[str] = None
    version_name: Optional[str] = "1.0.0"
    version_code: int = 1
    share_code: Optional[str] = None
    module_type: str = "extension"


class UpdateModuleRequest(BaseModel):
    name: Optional[str] = Field(None, min_length=1, max_length=100)
    description: Optional[str] = None
    category: Optional[str] = None
    tags: Optional[str] = None
    icon: Optional[str] = None


class ReviewModuleRequest(BaseModel):
    rating: int = Field(..., ge=1, le=5)
    comment: Optional[str] = Field(None, max_length=1000)
    content: Optional[str] = Field(None, max_length=1000)
    device_model: Optional[str] = None


class ReportModuleRequest(BaseModel):
    reason: str = Field(..., min_length=1, max_length=200)
    details: Optional[str] = None


@router.get("", response_model=ApiResponse)
def list_store_modules(
    category: Optional[str] = None,
    search: Optional[str] = None,
    sort: str = Query("downloads"),
    order: str = Query("desc"),
    module_type: Optional[str] = None,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    """List published extension/browser modules."""
    query = db.query(StoreModule).filter(
        StoreModule.is_active == True,
        StoreModule.module_type != "app",
    ).options(joinedload(StoreModule.author))

    if module_type:
        query = query.filter(StoreModule.module_type == module_type)
    if category and category != "all":
        query = query.filter(StoreModule.category == category)
    if search:
        s = f"%{search.strip()}%"
        query = query.filter(
            or_(
                StoreModule.name.ilike(s),
                StoreModule.description.ilike(s),
                StoreModule.tags.ilike(s),
            )
        )

    sort_col = {
        "downloads": StoreModule.downloads,
        "rating": StoreModule.rating,
        "likes": StoreModule.like_count,
        "created_at": StoreModule.created_at,
        "latest": StoreModule.created_at,
    }.get(sort, StoreModule.downloads)
    query = query.order_by(asc(sort_col) if order == "asc" else desc(sort_col))

    total = query.count()
    items = query.offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={
        "modules": [format_store_module(i) for i in items],
        "total": total,
        "page": page,
        "size": size,
    })


@router.get("/{module_id}", response_model=ApiResponse)
def get_module_detail(module_id: int, db: Session = Depends(get_db)):
    item = db.query(StoreModule).filter(
        StoreModule.id == module_id,
        StoreModule.is_active == True,
    ).options(joinedload(StoreModule.author)).first()
    if not item:
        raise HTTPException(status_code=404, detail="Module not found")
    item.view_count = (item.view_count or 0) + 1
    db.commit()
    return ApiResponse(data=format_store_module(item))


@router.post("", response_model=ApiResponse)
def publish_module(
    payload: PublishModuleRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = StoreModule(
        module_type=payload.module_type or "extension",
        name=payload.name.strip(),
        identifier=f"mod_{current_user.id}_{uuid.uuid4().hex[:10]}",
        description=payload.description,
        icon=payload.icon,
        category=payload.category or "utility",
        tags=payload.tags,
        version_name=payload.version_name or "1.0.0",
        version_code=payload.version_code,
        share_code=payload.share_code,
        author_id=current_user.id,
        is_active=True,
        is_approved=True,
        rating=5.0,
        rating_count=1,
    )
    db.add(mod)
    db.commit()
    db.refresh(mod)
    return ApiResponse(data=format_store_module(mod), message="Module published")


@router.put("/{module_id}", response_model=ApiResponse)
def update_module(
    module_id: int,
    payload: UpdateModuleRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    if mod.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")

    if payload.name is not None:
        mod.name = payload.name.strip()
    if payload.description is not None:
        mod.description = payload.description
    if payload.category is not None:
        mod.category = payload.category
    if payload.tags is not None:
        mod.tags = payload.tags
    if payload.icon is not None:
        mod.icon = payload.icon
    mod.updated_at = datetime.utcnow()
    db.commit()
    db.refresh(mod)
    return ApiResponse(data=format_store_module(mod), message="Module updated")


@router.delete("/{module_id}", response_model=ApiResponse)
def delete_module(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    if mod.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    db.delete(mod)
    db.commit()
    return ApiResponse(message="Module deleted")


@router.post("/{module_id}/download", response_model=ApiResponse)
def download_module(module_id: int, db: Session = Depends(get_db)):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    mod.downloads = (mod.downloads or 0) + 1
    db.commit()
    return ApiResponse(data={
        "storage_url_github": mod.storage_url_github,
        "storage_url_gitee": mod.storage_url_gitee,
        "share_code": mod.share_code or mod.identifier,
        "downloads": mod.downloads,
    })


@router.post("/{module_id}/review", response_model=ApiResponse)
def review_module(
    module_id: int,
    payload: ReviewModuleRequest,
    request: Request,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")

    text = (payload.comment or payload.content or "").strip()
    comment = ModuleComment(
        module_id=module_id,
        user_id=current_user.id,
        content=text,
        rating=payload.rating,
        device_model=payload.device_model,
        ip_address=request.client.host if request.client else None,
    )
    db.add(comment)

    curr_count = mod.rating_count or 0
    curr_rating = mod.rating or 5.0
    new_count = curr_count + 1
    mod.rating = round(((curr_rating * curr_count) + payload.rating) / new_count, 1)
    mod.rating_count = new_count
    if text:
        mod.comment_count = (mod.comment_count or 0) + 1
    db.commit()
    return ApiResponse(message="Review submitted")


@router.get("/{module_id}/reviews", response_model=ApiResponse)
def list_module_reviews(
    module_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    query = db.query(ModuleComment).filter(ModuleComment.module_id == module_id)
    total = query.count()
    items = query.order_by(desc(ModuleComment.created_at)).offset((page - 1) * size).limit(size).all()
    user_ids = {c.user_id for c in items if c.user_id}
    users = {u.id: u for u in db.query(User).filter(User.id.in_(user_ids)).all()} if user_ids else {}

    reviews = []
    for c in items:
        author = users.get(c.user_id)
        reviews.append({
            "id": c.id,
            "rating": c.rating or 5,
            "comment": c.content,
            "content": c.content,
            "author_name": author_display_name(author),
            "author_id": c.user_id or 0,
            "device_model": c.device_model,
            "ip_address": c.ip_address,
            "created_at": c.created_at.isoformat() if c.created_at else None,
        })
    return ApiResponse(data={"total": total, "page": page, "reviews": reviews})


@router.post("/{module_id}/like", response_model=ApiResponse)
def toggle_module_like(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")

    existing = db.query(ModuleLike).filter(
        ModuleLike.module_id == module_id,
        ModuleLike.user_id == current_user.id,
    ).first()
    if existing:
        db.delete(existing)
        mod.like_count = max(0, (mod.like_count or 0) - 1)
        liked = False
    else:
        db.add(ModuleLike(module_id=module_id, user_id=current_user.id))
        mod.like_count = (mod.like_count or 0) + 1
        liked = True
    db.commit()
    return ApiResponse(data={"liked": liked, "like_count": mod.like_count or 0})


@router.get("/{module_id}/like/status", response_model=ApiResponse)
def module_like_status(
    module_id: int,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    liked = False
    if current_user:
        liked = db.query(ModuleLike).filter(
            ModuleLike.module_id == module_id,
            ModuleLike.user_id == current_user.id,
        ).first() is not None
    return ApiResponse(data={"liked": liked, "like_count": mod.like_count or 0})


@router.post("/{module_id}/report", response_model=ApiResponse)
def report_module(
    module_id: int,
    payload: ReportModuleRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    db.add(ModuleReport(
        module_id=module_id,
        reporter_id=current_user.id,
        reason=payload.reason,
        details=payload.details,
    ))
    db.commit()
    return ApiResponse(message="Report submitted")
