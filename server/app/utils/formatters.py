"""Shared formatting helpers for store modules, community posts, users, and team badges."""
import json
from typing import Dict, List, Optional
from sqlalchemy.orm import Session

from app.models.user import User
from app.models.module_store import StoreModule
from app.models.community import Team, TeamMember


def parse_tags(raw_tags: Optional[str]) -> List[str]:
    if not raw_tags:
        return []
    stripped = raw_tags.strip()
    if stripped.startswith("["):
        try:
            parsed = json.loads(stripped)
            if isinstance(parsed, list):
                return [str(t).strip() for t in parsed if str(t).strip()]
        except Exception:
            pass
    return [t.strip() for t in stripped.split(",") if t.strip()]


def parse_json_list(raw: Optional[str]) -> list:
    if not raw:
        return []
    try:
        parsed = json.loads(raw)
        return parsed if isinstance(parsed, list) else []
    except Exception:
        return []


def author_display_name(user: Optional[User]) -> str:
    if not user:
        return "Developer"
    return user.username or (user.email.split("@")[0] if user.email else "Developer")


def get_team_badges_map(db: Session, user_ids: List[int]) -> Dict[int, List[dict]]:
    if not user_ids:
        return {}
    rows = (
        db.query(TeamMember, Team)
        .join(Team, TeamMember.team_id == Team.id)
        .filter(TeamMember.user_id.in_(set(user_ids)))
        .all()
    )
    badges: Dict[int, List[dict]] = {}
    for member, team in rows:
        badges.setdefault(member.user_id, []).append({
            "id": team.id,
            "name": team.name,
            "avatar_url": team.avatar_url,
            "role": member.role or "viewer",
        })
    return badges


def format_store_module(item: StoreModule) -> dict:
    author_name = author_display_name(item.author)
    return {
        "id": item.id,
        "name": item.name,
        "description": item.description,
        "icon": item.icon,
        "category": item.category or "utility",
        "tags": parse_tags(item.tags),
        "version_name": item.version_name or "1.0.0",
        "version_code": item.version_code or 1,
        "downloads": item.downloads or 0,
        "rating": float(item.rating or 5.0),
        "rating_count": item.rating_count or 1,
        "like_count": item.like_count or 0,
        "is_featured": bool(item.is_featured),
        "is_approved": bool(item.is_approved),
        "module_type": item.module_type or "extension",
        "author_name": author_name,
        "author_id": item.author_id or 0,
        "author": {
            "id": item.author_id or 0,
            "username": author_name,
            "avatar_url": item.author.avatar_url if item.author else None,
        },
        "share_code": item.share_code or item.identifier,
        "storage_url_github": item.storage_url_github,
        "storage_url_gitee": item.storage_url_gitee,
        "created_at": item.created_at.isoformat() if item.created_at else None,
        "updated_at": item.updated_at.isoformat() if item.updated_at else None,
    }
