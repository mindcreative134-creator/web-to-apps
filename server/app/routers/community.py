"""Community social feed, posts, comments, follows, module votes/favorites, and discovery API."""
from datetime import datetime
import json
from typing import Any, Dict, List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from sqlalchemy import desc
from sqlalchemy.orm import Session, joinedload

from app.database import get_db
from app.dependencies import get_current_user, get_optional_current_user
from app.models.community import (
    CommentLike,
    CommunityPost,
    ModuleFavorite,
    ModuleVote,
    PostBookmark,
    PostComment,
    PostLike,
    PostReport,
    UserFollow,
)
from app.models.module_store import ModuleComment, StoreModule
from app.models.report import ModuleReport
from app.models.user import User
from app.schemas.common import ApiResponse
from app.utils.formatters import (
    author_display_name,
    format_store_module,
    get_team_badges_map,
    parse_json_list,
)

router = APIRouter(prefix="/community", tags=["Community"])


class VoteModuleRequest(BaseModel):
    vote_type: str = "up"


class CommentRequest(BaseModel):
    content: str = Field(..., min_length=1, max_length=2000)
    parent_id: Optional[int] = None


class ReportBodyRequest(BaseModel):
    module_id: Optional[int] = None
    reason: str = Field(..., min_length=1, max_length=200)
    details: Optional[str] = None


class PostMediaInput(BaseModel):
    media_type: str = "image"
    url_github: Optional[str] = None
    url_gitee: Optional[str] = None
    thumbnail_url: Optional[str] = None


class PostAppLinkInput(BaseModel):
    link_type: str = "store"
    store_module_id: Optional[int] = None
    app_name: Optional[str] = None
    app_icon: Optional[str] = None
    app_description: Optional[str] = None


class CreatePostRequest(BaseModel):
    content: str = Field(..., min_length=1, max_length=10000)
    post_type: str = "discussion"
    tags: List[str] = Field(default_factory=list)
    media: List[PostMediaInput] = Field(default_factory=list)
    app_links: List[PostAppLinkInput] = Field(default_factory=list)
    app_name: Optional[str] = None
    app_icon_url: Optional[str] = None
    source_type: Optional[str] = None
    source_url: Optional[str] = None
    project_recipe: Optional[str] = None
    title: Optional[str] = None
    difficulty: Optional[str] = None
    steps: Optional[List[dict]] = None


class EditPostRequest(BaseModel):
    content: str = Field(..., min_length=1, max_length=10000)


def _build_post_dict(
    db: Session,
    post: CommunityPost,
    current_user: Optional[User],
    badges_map: Optional[Dict[int, List[dict]]] = None,
) -> dict:
    badges = (badges_map or {}).get(post.author_id, [])
    author_name = author_display_name(post.author)
    is_liked = False
    author_is_following = False
    if current_user:
        is_liked = (
            db.query(PostLike)
            .filter(PostLike.post_id == post.id, PostLike.user_id == current_user.id)
            .first()
            is not None
        )
        if post.author_id != current_user.id:
            author_is_following = (
                db.query(UserFollow)
                .filter(UserFollow.follower_id == current_user.id, UserFollow.following_id == post.author_id)
                .first()
                is not None
            )

    raw_media = parse_json_list(post.media_json)
    media_out = [
        {
            "id": idx + 1,
            "media_type": m.get("media_type", "image"),
            "url_github": m.get("url_github"),
            "url_gitee": m.get("url_gitee"),
            "thumbnail_url": m.get("thumbnail_url"),
        }
        for idx, m in enumerate(raw_media)
        if isinstance(m, dict)
    ]

    raw_links = parse_json_list(post.app_links_json)
    links_out = [
        {
            "id": idx + 1,
            "link_type": l.get("link_type", "store"),
            "store_module_id": l.get("store_module_id"),
            "app_name": l.get("app_name"),
            "app_icon": l.get("app_icon"),
            "app_description": l.get("app_description"),
            "store_module_downloads": l.get("store_module_downloads"),
            "store_module_rating": l.get("store_module_rating"),
            "store_module_type": l.get("store_module_type"),
        }
        for idx, l in enumerate(raw_links)
        if isinstance(l, dict)
    ]

    author_dict = {
        "id": post.author_id,
        "username": author_name,
        "display_name": post.author.username if post.author else author_name,
        "avatar_url": post.author.avatar_url if post.author else None,
        "is_developer": bool(post.author and (post.author.is_pro or post.author.is_admin)),
        "team_badges": badges,
    }

    return {
        "id": post.id,
        "content": post.content,
        "created_at": post.created_at.isoformat() if post.created_at else None,
        "like_count": post.like_count or 0,
        "share_count": post.share_count or 0,
        "comment_count": post.comment_count or 0,
        "view_count": post.view_count or 0,
        "is_liked": is_liked,
        "is_own_post": bool(current_user and current_user.id == post.author_id),
        "author_is_following": author_is_following,
        "author_id": post.author_id,
        "author_username": author_name,
        "author_display_name": author_dict["display_name"],
        "author_avatar_url": author_dict["avatar_url"],
        "author_is_developer": author_dict["is_developer"],
        "author_team_badges": badges,
        "author": author_dict,
        "tags": parse_json_list(post.tags_json),
        "media": media_out,
        "app_links": links_out,
        "post_type": post.post_type or "discussion",
        "app_name": post.app_name,
        "app_icon_url": post.app_icon_url,
        "source_type": post.source_type,
        "has_recipe": bool(post.project_recipe),
        "recipe_import_count": post.recipe_import_count or 0,
        "title": post.title,
        "difficulty": post.difficulty,
        "is_resolved": post.is_resolved,
    }


def _format_posts_list(db: Session, posts: List[CommunityPost], current_user: Optional[User]) -> List[dict]:
    badges_map = get_team_badges_map(db, [p.author_id for p in posts])
    return [_build_post_dict(db, p, current_user, badges_map) for p in posts]


def _format_user_card(db: Session, u: User, viewer: Optional[User], badges_map: Dict[int, List[dict]]) -> dict:
    app_count = db.query(StoreModule).filter(StoreModule.author_id == u.id, StoreModule.module_type == "app").count()
    mod_count = db.query(StoreModule).filter(StoreModule.author_id == u.id, StoreModule.module_type != "app").count()
    follower_count = db.query(UserFollow).filter(UserFollow.following_id == u.id).count()
    following_count = db.query(UserFollow).filter(UserFollow.follower_id == u.id).count()
    is_following = False
    if viewer and viewer.id != u.id:
        is_following = (
            db.query(UserFollow)
            .filter(UserFollow.follower_id == viewer.id, UserFollow.following_id == u.id)
            .first()
            is not None
        )
    return {
        "id": u.id,
        "username": author_display_name(u),
        "display_name": u.username,
        "avatar_url": u.avatar_url,
        "bio": None,
        "published_apps_count": app_count,
        "published_modules_count": mod_count,
        "module_count": mod_count,
        "follower_count": follower_count,
        "following_count": following_count,
        "is_following": is_following,
        "is_developer": bool(u.is_pro or u.is_admin),
        "team_badges": badges_map.get(u.id, []),
        "created_at": u.created_at.isoformat() if u.created_at else None,
    }


# ── Module Social Actions ──

@router.post("/modules/{module_id}/vote", response_model=ApiResponse)
def vote_module(
    module_id: int,
    payload: VoteModuleRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    existing = db.query(ModuleVote).filter(
        ModuleVote.module_id == module_id, ModuleVote.user_id == current_user.id
    ).first()
    if existing:
        existing.vote_type = payload.vote_type
    else:
        db.add(ModuleVote(module_id=module_id, user_id=current_user.id, vote_type=payload.vote_type))
    db.commit()
    return ApiResponse(message="Vote saved")


@router.delete("/modules/{module_id}/vote", response_model=ApiResponse)
def unvote_module(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    db.query(ModuleVote).filter(
        ModuleVote.module_id == module_id, ModuleVote.user_id == current_user.id
    ).delete()
    db.commit()
    return ApiResponse(message="Vote removed")


@router.post("/modules/{module_id}/favorite", response_model=ApiResponse)
def favorite_module(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    existing = db.query(ModuleFavorite).filter(
        ModuleFavorite.module_id == module_id, ModuleFavorite.user_id == current_user.id
    ).first()
    if not existing:
        db.add(ModuleFavorite(module_id=module_id, user_id=current_user.id))
        db.commit()
    return ApiResponse(message="Added to favorites")


@router.delete("/modules/{module_id}/favorite", response_model=ApiResponse)
def unfavorite_module(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    db.query(ModuleFavorite).filter(
        ModuleFavorite.module_id == module_id, ModuleFavorite.user_id == current_user.id
    ).delete()
    db.commit()
    return ApiResponse(message="Removed from favorites")


@router.get("/favorites", response_model=ApiResponse)
def list_favorites(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(ModuleFavorite).filter(ModuleFavorite.user_id == current_user.id)
    total = q.count()
    favs = q.order_by(desc(ModuleFavorite.created_at)).offset((page - 1) * size).limit(size).all()
    mod_ids = [f.module_id for f in favs]
    mods = (
        db.query(StoreModule).filter(StoreModule.id.in_(mod_ids)).options(joinedload(StoreModule.author)).all()
        if mod_ids else []
    )
    return ApiResponse(data={"modules": [format_store_module(m) for m in mods], "total": total})


@router.post("/modules/{module_id}/comments", response_model=ApiResponse)
def add_module_comment(
    module_id: int,
    payload: CommentRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    comment = ModuleComment(
        module_id=module_id,
        user_id=current_user.id,
        parent_id=payload.parent_id,
        content=payload.content.strip(),
    )
    db.add(comment)
    mod.comment_count = (mod.comment_count or 0) + 1
    db.commit()
    return ApiResponse(message="Comment added")


@router.get("/modules/{module_id}/comments", response_model=ApiResponse)
def list_module_comments(
    module_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    items = (
        db.query(ModuleComment)
        .filter(ModuleComment.module_id == module_id)
        .order_by(desc(ModuleComment.created_at))
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    user_ids = {c.user_id for c in items if c.user_id}
    users = {u.id: u for u in db.query(User).filter(User.id.in_(user_ids)).all()} if user_ids else {}
    return ApiResponse(data={
        "comments": [
            {
                "id": c.id,
                "content": c.content,
                "user_id": c.user_id or 0,
                "user_name": author_display_name(users.get(c.user_id)),
                "user_avatar": users[c.user_id].avatar_url if c.user_id in users else None,
                "parent_id": c.parent_id,
                "created_at": c.created_at.isoformat() if c.created_at else None,
                "updated_at": c.updated_at.isoformat() if c.updated_at else None,
            }
            for c in items
        ]
    })


@router.delete("/comments/{comment_id}", response_model=ApiResponse)
def delete_module_comment(
    comment_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    comment = db.query(ModuleComment).filter(ModuleComment.id == comment_id).first()
    if not comment:
        raise HTTPException(status_code=404, detail="Comment not found")
    if comment.user_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    db.delete(comment)
    db.commit()
    return ApiResponse(message="Comment deleted")


@router.post("/reports", response_model=ApiResponse)
def submit_report(
    payload: ReportBodyRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if payload.module_id:
        db.add(ModuleReport(
            module_id=payload.module_id,
            reporter_id=current_user.id,
            reason=payload.reason,
            details=payload.details,
        ))
        db.commit()
    return ApiResponse(message="Report submitted")


@router.get("/modules/trending", response_model=ApiResponse)
def trending_modules(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    items = (
        db.query(StoreModule)
        .filter(StoreModule.is_active == True)
        .options(joinedload(StoreModule.author))
        .order_by(desc(StoreModule.downloads), desc(StoreModule.like_count))
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    return ApiResponse(data=[format_store_module(i) for i in items])


@router.get("/modules/featured", response_model=ApiResponse)
def featured_modules(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    items = (
        db.query(StoreModule)
        .filter(StoreModule.is_active == True, StoreModule.is_featured == True)
        .options(joinedload(StoreModule.author))
        .order_by(desc(StoreModule.downloads))
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    return ApiResponse(data=[format_store_module(i) for i in items])


@router.get("/me/modules", response_model=ApiResponse)
def my_published_modules(
    page: int = Query(1, ge=1),
    size: int = Query(50, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(StoreModule).filter(StoreModule.author_id == current_user.id, StoreModule.module_type != "app")
    total = q.count()
    items = q.options(joinedload(StoreModule.author)).order_by(desc(StoreModule.created_at)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"modules": [format_store_module(i) for i in items], "total": total})


# ── Social Follow & User Profiles ──

@router.post("/users/{user_id}/follow", response_model=ApiResponse)
def follow_user(
    user_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if user_id == current_user.id:
        raise HTTPException(status_code=400, detail="Cannot follow yourself")
    existing = db.query(UserFollow).filter(
        UserFollow.follower_id == current_user.id, UserFollow.following_id == user_id
    ).first()
    if not existing:
        db.add(UserFollow(follower_id=current_user.id, following_id=user_id))
        db.commit()
    return ApiResponse(message="Followed")


@router.delete("/users/{user_id}/follow", response_model=ApiResponse)
def unfollow_user(
    user_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    db.query(UserFollow).filter(
        UserFollow.follower_id == current_user.id, UserFollow.following_id == user_id
    ).delete()
    db.commit()
    return ApiResponse(message="Unfollowed")


@router.get("/users/search", response_model=ApiResponse)
def search_users(
    q: str = Query(""),
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    query = db.query(User).filter(User.is_active == True)
    if q.strip():
        like_q = f"%{q.strip()}%"
        query = query.filter((User.username.ilike(like_q)) | (User.email.ilike(like_q)))
    users = query.offset((page - 1) * size).limit(size).all()
    badges_map = get_team_badges_map(db, [u.id for u in users])
    return ApiResponse(data={"users": [_format_user_card(db, u, current_user, badges_map) for u in users]})


@router.get("/users/{user_id}/followers", response_model=ApiResponse)
def user_followers(
    user_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    follows = (
        db.query(UserFollow)
        .filter(UserFollow.following_id == user_id)
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    uids = [f.follower_id for f in follows]
    users = db.query(User).filter(User.id.in_(uids)).all() if uids else []
    badges_map = get_team_badges_map(db, uids)
    return ApiResponse(data={"users": [_format_user_card(db, u, current_user, badges_map) for u in users]})


@router.get("/users/{user_id}/following", response_model=ApiResponse)
def user_following(
    user_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    follows = (
        db.query(UserFollow)
        .filter(UserFollow.follower_id == user_id)
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    uids = [f.following_id for f in follows]
    users = db.query(User).filter(User.id.in_(uids)).all() if uids else []
    badges_map = get_team_badges_map(db, uids)
    return ApiResponse(data={"users": [_format_user_card(db, u, current_user, badges_map) for u in users]})


@router.get("/users/{user_id}/modules", response_model=ApiResponse)
def get_user_modules(
    user_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    q = db.query(StoreModule).filter(StoreModule.author_id == user_id, StoreModule.is_active == True)
    total = q.count()
    items = q.options(joinedload(StoreModule.author)).order_by(desc(StoreModule.created_at)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"modules": [format_store_module(i) for i in items], "total": total})


@router.get("/users/{user_id}/activity", response_model=ApiResponse)
def get_user_activity(user_id: int, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found")
    is_online = False
    if user.last_heartbeat_at:
        is_online = (datetime.utcnow() - user.last_heartbeat_at).total_seconds() < 300
    total_sec = int(user.total_online_seconds or 0)
    return ApiResponse(data={
        "is_online": is_online,
        "last_seen_at": user.last_heartbeat_at.isoformat() if user.last_heartbeat_at else None,
        "today_seconds": min(total_sec, 86400),
        "month_seconds": total_sec,
        "year_seconds": total_sec,
    })


@router.get("/users/{user_id}", response_model=ApiResponse)
def get_community_user_profile(
    user_id: int,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found")
    badges_map = get_team_badges_map(db, [user.id])
    return ApiResponse(data=_format_user_card(db, user, current_user, badges_map))


@router.post("/activity/heartbeat", response_model=ApiResponse)
def community_heartbeat(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    current_user.last_heartbeat_at = datetime.utcnow()
    current_user.total_online_seconds = (current_user.total_online_seconds or 0) + 60
    db.commit()
    return ApiResponse(message="Heartbeat recorded")


# ── Feed, Tags, Discover ──

@router.get("/feed", response_model=ApiResponse)
def community_feed(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    posts = (
        db.query(CommunityPost)
        .filter(CommunityPost.is_deleted == False)
        .options(joinedload(CommunityPost.author))
        .order_by(desc(CommunityPost.created_at))
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    return ApiResponse(data=_format_posts_list(db, posts, current_user))


@router.get("/feed/following", response_model=ApiResponse)
def following_feed(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    following_ids = [
        f.following_id
        for f in db.query(UserFollow).filter(UserFollow.follower_id == current_user.id).all()
    ]
    if not following_ids:
        return ApiResponse(data={"posts": [], "total": 0})
    q = (
        db.query(CommunityPost)
        .filter(CommunityPost.is_deleted == False, CommunityPost.author_id.in_(following_ids))
        .options(joinedload(CommunityPost.author))
    )
    total = q.count()
    posts = q.order_by(desc(CommunityPost.created_at)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"posts": _format_posts_list(db, posts, current_user), "total": total})


@router.get("/feed/trending", response_model=ApiResponse)
def trending_feed(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(CommunityPost).filter(CommunityPost.is_deleted == False).options(joinedload(CommunityPost.author))
    total = q.count()
    posts = q.order_by(desc(CommunityPost.like_count), desc(CommunityPost.view_count)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"posts": _format_posts_list(db, posts, current_user), "total": total})


@router.get("/tags", response_model=ApiResponse)
def get_community_tags():
    categories = {
        "General": ["showcase", "tutorial", "question", "discussion", "template"],
        "Platform": ["android", "pwa", "webapp", "userscript", "extension"],
        "Design": ["ui", "dark-mode", "material3", "responsive"],
    }
    all_tags = [tag for group in categories.values() for tag in group]
    return ApiResponse(data={"categories": categories, "all": all_tags})


@router.get("/discover", response_model=ApiResponse)
def get_discover(
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    base = db.query(CommunityPost).filter(CommunityPost.is_deleted == False).options(joinedload(CommunityPost.author))
    featured = base.filter(CommunityPost.post_type == "showcase").order_by(desc(CommunityPost.like_count)).limit(10).all()
    trending = base.order_by(desc(CommunityPost.like_count), desc(CommunityPost.comment_count)).limit(10).all()
    tutorials = base.filter(CommunityPost.post_type == "tutorial").order_by(desc(CommunityPost.created_at)).limit(10).all()
    questions = (
        base.filter(CommunityPost.post_type == "question")
        .order_by(desc(CommunityPost.created_at))
        .limit(10)
        .all()
    )
    return ApiResponse(data={
        "featured_showcases": _format_posts_list(db, featured, current_user),
        "trending": _format_posts_list(db, trending, current_user),
        "latest_tutorials": _format_posts_list(db, tutorials, current_user),
        "unanswered_questions": _format_posts_list(db, questions, current_user),
    })


# ── Community Posts CRUD ──

@router.get("/posts", response_model=ApiResponse)
def list_posts(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    tag: Optional[str] = None,
    search: Optional[str] = None,
    post_type: Optional[str] = None,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(CommunityPost).filter(CommunityPost.is_deleted == False).options(joinedload(CommunityPost.author))
    if post_type:
        q = q.filter(CommunityPost.post_type == post_type)
    if tag:
        q = q.filter(CommunityPost.tags_json.ilike(f"%{tag.strip()}%"))
    if search:
        s = f"%{search.strip()}%"
        q = q.filter((CommunityPost.content.ilike(s)) | (CommunityPost.title.ilike(s)))
    total = q.count()
    posts = q.order_by(desc(CommunityPost.created_at)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"posts": _format_posts_list(db, posts, current_user), "total": total})


@router.get("/posts/user/{user_id}", response_model=ApiResponse)
def list_user_posts(
    user_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    q = (
        db.query(CommunityPost)
        .filter(CommunityPost.is_deleted == False, CommunityPost.author_id == user_id)
        .options(joinedload(CommunityPost.author))
    )
    total = q.count()
    posts = q.order_by(desc(CommunityPost.created_at)).offset((page - 1) * size).limit(size).all()
    return ApiResponse(data={"posts": _format_posts_list(db, posts, current_user), "total": total})


@router.post("/posts", response_model=ApiResponse)
def create_post(
    payload: CreatePostRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = CommunityPost(
        author_id=current_user.id,
        post_type=payload.post_type or "discussion",
        title=payload.title,
        content=payload.content.strip(),
        tags_json=json.dumps(payload.tags),
        media_json=json.dumps([m.model_dump() for m in payload.media]),
        app_links_json=json.dumps([a.model_dump() for a in payload.app_links]),
        app_name=payload.app_name,
        app_icon_url=payload.app_icon_url,
        source_type=payload.source_type,
        source_url=payload.source_url,
        project_recipe=payload.project_recipe,
        difficulty=payload.difficulty,
        steps_json=json.dumps(payload.steps) if payload.steps else None,
        is_resolved=False if payload.post_type == "question" else None,
    )
    db.add(post)
    db.commit()
    db.refresh(post)
    badges_map = get_team_badges_map(db, [current_user.id])
    return ApiResponse(data=_build_post_dict(db, post, current_user, badges_map), message="Post created")


@router.get("/posts/{post_id}", response_model=ApiResponse)
def get_post(
    post_id: int,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    post = (
        db.query(CommunityPost)
        .filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False)
        .options(joinedload(CommunityPost.author))
        .first()
    )
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    post.view_count = (post.view_count or 0) + 1
    db.commit()
    badges_map = get_team_badges_map(db, [post.author_id])
    return ApiResponse(data=_build_post_dict(db, post, current_user, badges_map))


@router.put("/posts/{post_id}", response_model=ApiResponse)
def edit_post(
    post_id: int,
    payload: EditPostRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = db.query(CommunityPost).filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False).first()
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    if post.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    post.content = payload.content.strip()
    db.commit()
    db.refresh(post)
    badges_map = get_team_badges_map(db, [post.author_id])
    return ApiResponse(data=_build_post_dict(db, post, current_user, badges_map))


@router.delete("/posts/{post_id}", response_model=ApiResponse)
def delete_post(
    post_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = db.query(CommunityPost).filter(CommunityPost.id == post_id).first()
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    if post.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    post.is_deleted = True
    db.commit()
    return ApiResponse(message="Post deleted")


@router.post("/posts/{post_id}/like", response_model=ApiResponse)
def toggle_post_like(
    post_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = db.query(CommunityPost).filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False).first()
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    existing = db.query(PostLike).filter(PostLike.post_id == post_id, PostLike.user_id == current_user.id).first()
    if existing:
        db.delete(existing)
        post.like_count = max(0, (post.like_count or 0) - 1)
        liked = False
    else:
        db.add(PostLike(post_id=post_id, user_id=current_user.id))
        post.like_count = (post.like_count or 0) + 1
        liked = True
    db.commit()
    return ApiResponse(data={"liked": liked, "like_count": post.like_count})


@router.post("/posts/{post_id}/share", response_model=ApiResponse)
def share_post(
    post_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = db.query(CommunityPost).filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False).first()
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    post.share_count = (post.share_count or 0) + 1
    db.commit()
    return ApiResponse(message="Share recorded")


@router.post("/posts/{post_id}/bookmark", response_model=ApiResponse)
def toggle_post_bookmark(
    post_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    existing = db.query(PostBookmark).filter(
        PostBookmark.post_id == post_id, PostBookmark.user_id == current_user.id
    ).first()
    if existing:
        db.delete(existing)
        bookmarked = False
    else:
        db.add(PostBookmark(post_id=post_id, user_id=current_user.id))
        bookmarked = True
    db.commit()
    return ApiResponse(data={"bookmarked": bookmarked})


def _format_post_comment(c: PostComment, badges_map: Dict[int, List[dict]]) -> dict:
    uname = author_display_name(c.author)
    badges = badges_map.get(c.author_id, [])
    author_dict = {
        "id": c.author_id,
        "username": uname,
        "display_name": c.author.username if c.author else uname,
        "avatar_url": c.author.avatar_url if c.author else None,
        "is_developer": bool(c.author and (c.author.is_pro or c.author.is_admin)),
        "team_badges": badges,
    }
    return {
        "id": c.id,
        "content": c.content,
        "created_at": c.created_at.isoformat() if c.created_at else None,
        "like_count": c.like_count or 0,
        "parent_id": c.parent_id,
        "author_id": c.author_id,
        "author_username": uname,
        "author_display_name": author_dict["display_name"],
        "author_avatar_url": author_dict["avatar_url"],
        "author_is_developer": author_dict["is_developer"],
        "author_team_badges": badges,
        "author": author_dict,
        "replies": [],
    }


@router.get("/posts/{post_id}/comments", response_model=ApiResponse)
def list_post_comments(
    post_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(30, ge=1, le=100),
    db: Session = Depends(get_db),
):
    q = db.query(PostComment).filter(PostComment.post_id == post_id, PostComment.is_deleted == False)
    total = q.count()
    items = q.options(joinedload(PostComment.author)).order_by(PostComment.created_at).offset((page - 1) * size).limit(size).all()
    badges_map = get_team_badges_map(db, [c.author_id for c in items])
    return ApiResponse(data={
        "total": total,
        "page": page,
        "comments": [_format_post_comment(c, badges_map) for c in items],
    })


@router.post("/posts/{post_id}/comment", response_model=ApiResponse)
def add_post_comment(
    post_id: int,
    payload: CommentRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = db.query(CommunityPost).filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False).first()
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    c = PostComment(
        post_id=post_id,
        author_id=current_user.id,
        parent_id=payload.parent_id,
        content=payload.content.strip(),
    )
    db.add(c)
    post.comment_count = (post.comment_count or 0) + 1
    db.commit()
    db.refresh(c)
    badges_map = get_team_badges_map(db, [current_user.id])
    return ApiResponse(data=_format_post_comment(c, badges_map))


@router.post("/posts/{post_id}/comments/{comment_id}/like", response_model=ApiResponse)
def toggle_post_comment_like(
    post_id: int,
    comment_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    c = db.query(PostComment).filter(PostComment.id == comment_id, PostComment.post_id == post_id).first()
    if not c:
        raise HTTPException(status_code=404, detail="Comment not found")
    existing = db.query(CommentLike).filter(
        CommentLike.comment_id == comment_id, CommentLike.user_id == current_user.id
    ).first()
    if existing:
        db.delete(existing)
        c.like_count = max(0, (c.like_count or 0) - 1)
        liked = False
    else:
        db.add(CommentLike(comment_id=comment_id, user_id=current_user.id))
        c.like_count = (c.like_count or 0) + 1
        liked = True
    db.commit()
    return ApiResponse(data={"liked": liked, "like_count": c.like_count})


@router.delete("/posts/{post_id}/comments/{comment_id}", response_model=ApiResponse)
def delete_post_comment(
    post_id: int,
    comment_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    c = db.query(PostComment).filter(PostComment.id == comment_id, PostComment.post_id == post_id).first()
    if not c:
        raise HTTPException(status_code=404, detail="Comment not found")
    if c.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    c.is_deleted = True
    db.commit()
    return ApiResponse(message="Comment deleted")


@router.post("/posts/{post_id}/report", response_model=ApiResponse)
def report_post(
    post_id: int,
    payload: ReportBodyRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    db.add(PostReport(
        post_id=post_id,
        reporter_id=current_user.id,
        reason=payload.reason,
        details=payload.details,
    ))
    db.commit()
    return ApiResponse(message="Report submitted")


@router.post("/posts/{post_id}/import-recipe", response_model=ApiResponse)
def import_recipe(
    post_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    post = (
        db.query(CommunityPost)
        .filter(CommunityPost.id == post_id, CommunityPost.is_deleted == False)
        .options(joinedload(CommunityPost.author))
        .first()
    )
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    post.recipe_import_count = (post.recipe_import_count or 0) + 1
    db.commit()

    recipe_obj: Dict[str, Any] = {}
    if post.project_recipe:
        try:
            recipe_obj = json.loads(post.project_recipe)
        except Exception:
            recipe_obj = {"raw": post.project_recipe}

    return ApiResponse(data={
        "recipe": recipe_obj,
        "app_name": post.app_name,
        "app_icon_url": post.app_icon_url,
        "source_type": post.source_type,
        "author": {
            "id": post.author_id,
            "username": author_display_name(post.author),
        },
    })
