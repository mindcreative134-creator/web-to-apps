"""Teams, Module-Team attribution, and Team Works API (/api/v1/teams/*, /module-team/*)."""
from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from sqlalchemy import desc
from sqlalchemy.orm import Session, joinedload

from app.database import get_db
from app.dependencies import get_current_user, get_optional_current_user
from app.models.community import ModuleTeamContributor, Team, TeamJoinRequest, TeamMember
from app.models.module_store import StoreModule
from app.models.user import User
from app.schemas.common import ApiResponse
from app.utils.formatters import author_display_name

router = APIRouter(tags=["Teams"])


class CreateTeamRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    description: Optional[str] = None
    is_public: bool = True


class InviteMemberRequest(BaseModel):
    username: str = Field(..., min_length=1, max_length=100)
    role: str = "viewer"


class JoinTeamRequestBody(BaseModel):
    message: Optional[str] = None


class ReviewJoinRequestBody(BaseModel):
    action: str = Field(..., pattern="^(approve|reject)$")
    role: str = "viewer"


class ContributorPayload(BaseModel):
    user_id: int
    contributor_role: str = "member"
    contribution_points: int = 0
    description: Optional[str] = None


class ModuleTeamPayload(BaseModel):
    team_id: int
    contributors: List[ContributorPayload] = Field(default_factory=list)


def _format_team_item(db: Session, team: Team) -> dict:
    member_count = db.query(TeamMember).filter(TeamMember.team_id == team.id).count()
    pending_count = (
        db.query(TeamJoinRequest)
        .filter(TeamJoinRequest.team_id == team.id, TeamJoinRequest.status == "pending")
        .count()
    )
    return {
        "id": team.id,
        "name": team.name,
        "description": team.description,
        "owner_name": author_display_name(team.owner),
        "owner_id": team.owner_id,
        "member_count": member_count,
        "pending_requests": pending_count,
        "is_public": bool(team.is_public),
        "created_at": team.created_at.isoformat() if team.created_at else None,
    }


def _require_team_manager(db: Session, team_id: int, user: User) -> Team:
    team = db.query(Team).filter(Team.id == team_id).first()
    if not team:
        raise HTTPException(status_code=404, detail="Team not found")
    if team.owner_id == user.id or user.is_admin:
        return team
    member = (
        db.query(TeamMember)
        .filter(TeamMember.team_id == team_id, TeamMember.user_id == user.id)
        .first()
    )
    if not member or member.role not in ("owner", "admin"):
        raise HTTPException(status_code=403, detail="Insufficient team permissions")
    return team


@router.get("/teams", response_model=ApiResponse)
def list_my_teams(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    member_team_ids = [
        r.team_id
        for r in db.query(TeamMember).filter(TeamMember.user_id == current_user.id).all()
    ]
    query = db.query(Team).options(joinedload(Team.owner))
    if member_team_ids:
        teams = query.filter(
            (Team.owner_id == current_user.id) | (Team.id.in_(member_team_ids))
        ).order_by(desc(Team.created_at)).all()
    else:
        teams = query.filter(Team.owner_id == current_user.id).order_by(desc(Team.created_at)).all()

    owned_count = db.query(Team).filter(Team.owner_id == current_user.id).count()
    tier = (current_user.pro_plan or ("pro" if current_user.is_pro else "free")).lower()
    if current_user.is_admin or "ultra" in tier:
        quota_limit, member_limit = 20, 100
    elif current_user.is_pro or "pro" in tier:
        quota_limit, member_limit = 5, 30
    else:
        quota_limit, member_limit = 1, 5

    return ApiResponse(data={
        "teams": [_format_team_item(db, t) for t in teams],
        "quota_used": owned_count,
        "quota_limit": quota_limit,
        "member_limit": member_limit,
        "tier": tier,
    })


@router.post("/teams", response_model=ApiResponse)
def create_team(
    payload: CreateTeamRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    team = Team(
        name=payload.name.strip(),
        description=payload.description,
        owner_id=current_user.id,
        is_public=payload.is_public,
    )
    db.add(team)
    db.flush()
    db.add(TeamMember(team_id=team.id, user_id=current_user.id, role="owner", contribution=0))
    db.commit()
    db.refresh(team)
    return ApiResponse(data=_format_team_item(db, team), message="Team created")


@router.get("/teams/search", response_model=ApiResponse)
def search_teams(
    q: str = Query("", alias="q"),
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    query = db.query(Team).filter(Team.is_public == True).options(joinedload(Team.owner))
    if q.strip():
        like_q = f"%{q.strip()}%"
        query = query.filter((Team.name.ilike(like_q)) | (Team.description.ilike(like_q)))

    total = query.count()
    items = query.order_by(desc(Team.created_at)).offset((page - 1) * size).limit(size).all()

    my_memberships = {
        m.team_id
        for m in db.query(TeamMember).filter(TeamMember.user_id == current_user.id).all()
    }
    pending_reqs = {
        r.team_id
        for r in db.query(TeamJoinRequest)
        .filter(TeamJoinRequest.user_id == current_user.id, TeamJoinRequest.status == "pending")
        .all()
    }

    results = []
    for t in items:
        count = db.query(TeamMember).filter(TeamMember.team_id == t.id).count()
        results.append({
            "id": t.id,
            "name": t.name,
            "description": t.description,
            "owner_name": author_display_name(t.owner),
            "owner_id": t.owner_id,
            "member_count": count,
            "is_member": t.id in my_memberships or t.owner_id == current_user.id,
            "has_pending_request": t.id in pending_reqs,
            "created_at": t.created_at.isoformat() if t.created_at else None,
        })
    return ApiResponse(data={"teams": results, "total": total, "page": page})


@router.delete("/teams/{team_id}", response_model=ApiResponse)
def delete_team(
    team_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    team = db.query(Team).filter(Team.id == team_id).first()
    if not team:
        raise HTTPException(status_code=404, detail="Team not found")
    if team.owner_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Only team owner can delete team")
    db.delete(team)
    db.commit()
    return ApiResponse(message="Team deleted")


@router.get("/teams/{team_id}/members", response_model=ApiResponse)
def list_team_members(
    team_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    team = db.query(Team).filter(Team.id == team_id).first()
    if not team:
        raise HTTPException(status_code=404, detail="Team not found")
    members = (
        db.query(TeamMember)
        .filter(TeamMember.team_id == team_id)
        .options(joinedload(TeamMember.user))
        .order_by(desc(TeamMember.contribution))
        .all()
    )
    return ApiResponse(data={
        "members": [
            {
                "id": m.id,
                "user_id": m.user_id,
                "username": author_display_name(m.user),
                "display_name": m.user.username if m.user else None,
                "avatar_url": m.user.avatar_url if m.user else None,
                "role": m.role or "viewer",
                "contribution": m.contribution or 0,
                "created_at": m.created_at.isoformat() if m.created_at else None,
            }
            for m in members
        ]
    })


@router.post("/teams/{team_id}/members", response_model=ApiResponse)
def invite_team_member(
    team_id: int,
    payload: InviteMemberRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _require_team_manager(db, team_id, current_user)
    target = (
        db.query(User)
        .filter((User.username == payload.username.strip()) | (User.email == payload.username.strip()))
        .first()
    )
    if not target:
        raise HTTPException(status_code=404, detail="User not found")
    existing = (
        db.query(TeamMember)
        .filter(TeamMember.team_id == team_id, TeamMember.user_id == target.id)
        .first()
    )
    if existing:
        existing.role = payload.role
    else:
        db.add(TeamMember(team_id=team_id, user_id=target.id, role=payload.role, contribution=0))
    db.commit()
    return ApiResponse(message="Member added")


@router.delete("/teams/{team_id}/members/{member_id}", response_model=ApiResponse)
def remove_team_member(
    team_id: int,
    member_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    team = _require_team_manager(db, team_id, current_user)
    member = (
        db.query(TeamMember)
        .filter(TeamMember.id == member_id, TeamMember.team_id == team_id)
        .first()
    )
    if not member:
        raise HTTPException(status_code=404, detail="Member not found")
    if member.user_id == team.owner_id:
        raise HTTPException(status_code=400, detail="Cannot remove team owner")
    db.delete(member)
    db.commit()
    return ApiResponse(message="Member removed")


@router.post("/teams/{team_id}/join", response_model=ApiResponse)
def request_join_team(
    team_id: int,
    payload: JoinTeamRequestBody = JoinTeamRequestBody(),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    team = db.query(Team).filter(Team.id == team_id).first()
    if not team:
        raise HTTPException(status_code=404, detail="Team not found")
    is_member = (
        db.query(TeamMember)
        .filter(TeamMember.team_id == team_id, TeamMember.user_id == current_user.id)
        .first()
    )
    if is_member:
        raise HTTPException(status_code=400, detail="Already a member")
    pending = (
        db.query(TeamJoinRequest)
        .filter(
            TeamJoinRequest.team_id == team_id,
            TeamJoinRequest.user_id == current_user.id,
            TeamJoinRequest.status == "pending",
        )
        .first()
    )
    if pending:
        return ApiResponse(message="Join request already pending")
    db.add(TeamJoinRequest(team_id=team_id, user_id=current_user.id, message=payload.message))
    db.commit()
    return ApiResponse(message="Join request submitted")


@router.get("/teams/{team_id}/join-requests", response_model=ApiResponse)
def list_join_requests(
    team_id: int,
    status: str = Query("pending"),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _require_team_manager(db, team_id, current_user)
    reqs = (
        db.query(TeamJoinRequest)
        .filter(TeamJoinRequest.team_id == team_id, TeamJoinRequest.status == status)
        .options(joinedload(TeamJoinRequest.user))
        .order_by(desc(TeamJoinRequest.created_at))
        .all()
    )
    return ApiResponse(data={
        "requests": [
            {
                "id": r.id,
                "user_id": r.user_id,
                "username": author_display_name(r.user),
                "display_name": r.user.username if r.user else None,
                "avatar_url": r.user.avatar_url if r.user else None,
                "message": r.message,
                "status": r.status,
                "created_at": r.created_at.isoformat() if r.created_at else None,
            }
            for r in reqs
        ]
    })


@router.put("/teams/{team_id}/join-requests/{request_id}", response_model=ApiResponse)
def review_join_request(
    team_id: int,
    request_id: int,
    payload: ReviewJoinRequestBody,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _require_team_manager(db, team_id, current_user)
    req_obj = (
        db.query(TeamJoinRequest)
        .filter(TeamJoinRequest.id == request_id, TeamJoinRequest.team_id == team_id)
        .first()
    )
    if not req_obj:
        raise HTTPException(status_code=404, detail="Join request not found")

    if payload.action == "approve":
        req_obj.status = "approved"
        existing = (
            db.query(TeamMember)
            .filter(TeamMember.team_id == team_id, TeamMember.user_id == req_obj.user_id)
            .first()
        )
        if not existing:
            db.add(TeamMember(team_id=team_id, user_id=req_obj.user_id, role=payload.role, contribution=0))
    else:
        req_obj.status = "rejected"
    db.commit()
    return ApiResponse(message=f"Request {req_obj.status}")


@router.get("/teams/{team_id}/ranking", response_model=ApiResponse)
def team_ranking(
    team_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    members = (
        db.query(TeamMember)
        .filter(TeamMember.team_id == team_id)
        .options(joinedload(TeamMember.user))
        .order_by(desc(TeamMember.contribution))
        .all()
    )
    return ApiResponse(data={
        "ranking": [
            {
                "rank": idx + 1,
                "member_id": m.id,
                "user_id": m.user_id,
                "username": author_display_name(m.user),
                "display_name": m.user.username if m.user else None,
                "avatar_url": m.user.avatar_url if m.user else None,
                "role": m.role or "viewer",
                "contribution": m.contribution or 0,
            }
            for idx, m in enumerate(members)
        ]
    })


@router.post("/module-team/{module_id}", response_model=ApiResponse)
def associate_module_team(
    module_id: int,
    payload: ModuleTeamPayload,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    if mod.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")

    mod.team_id = payload.team_id
    db.query(ModuleTeamContributor).filter(ModuleTeamContributor.module_id == module_id).delete()
    for c in payload.contributors:
        db.add(ModuleTeamContributor(
            module_id=module_id,
            team_id=payload.team_id,
            user_id=c.user_id,
            contributor_role=c.contributor_role,
            contribution_points=c.contribution_points,
            description=c.description,
        ))
    db.commit()
    return ApiResponse(message="Module team updated")


@router.get("/module-team/{module_id}", response_model=ApiResponse)
def get_module_team(
    module_id: int,
    current_user: Optional[User] = Depends(get_optional_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod or not mod.team_id:
        return ApiResponse(data=None)
    team = db.query(Team).filter(Team.id == mod.team_id).first()
    if not team:
        return ApiResponse(data=None)

    contribs = (
        db.query(ModuleTeamContributor)
        .filter(ModuleTeamContributor.module_id == module_id)
        .options(joinedload(ModuleTeamContributor.user))
        .all()
    )
    return ApiResponse(data={
        "team_id": team.id,
        "team_name": team.name,
        "team_description": team.description,
        "contributors": [
            {
                "user_id": c.user_id,
                "username": author_display_name(c.user),
                "display_name": c.user.username if c.user else None,
                "avatar_url": c.user.avatar_url if c.user else None,
                "contributor_role": c.contributor_role,
                "contribution_points": c.contribution_points,
                "description": c.description,
            }
            for c in contribs
        ],
    })


@router.delete("/module-team/{module_id}", response_model=ApiResponse)
def remove_module_team(
    module_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    mod = db.query(StoreModule).filter(StoreModule.id == module_id).first()
    if not mod:
        raise HTTPException(status_code=404, detail="Module not found")
    if mod.author_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Permission denied")
    mod.team_id = None
    db.query(ModuleTeamContributor).filter(ModuleTeamContributor.module_id == module_id).delete()
    db.commit()
    return ApiResponse(message="Module team removed")


@router.get("/users/{user_id}/team-works", response_model=ApiResponse)
def get_user_team_works(
    user_id: int,
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    db: Session = Depends(get_db),
):
    q = db.query(ModuleTeamContributor).filter(ModuleTeamContributor.user_id == user_id)
    total = q.count()
    items = q.order_by(desc(ModuleTeamContributor.created_at)).offset((page - 1) * size).limit(size).all()

    works = []
    for c in items:
        mod = db.query(StoreModule).filter(StoreModule.id == c.module_id).options(joinedload(StoreModule.author)).first()
        team = db.query(Team).filter(Team.id == c.team_id).first()
        if mod:
            works.append({
                "id": mod.id,
                "name": mod.name,
                "module_type": mod.module_type or "app",
                "icon": mod.icon,
                "downloads": mod.downloads or 0,
                "rating": float(mod.rating or 5.0),
                "author_name": author_display_name(mod.author),
                "contributor_role": c.contributor_role or "member",
                "contribution_points": c.contribution_points or 0,
                "contribution_description": c.description,
                "team_id": c.team_id,
                "team_name": team.name if team else None,
            })
    return ApiResponse(data={"works": works, "total": total})
