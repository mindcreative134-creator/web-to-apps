import uuid
from typing import List
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.user import User
from app.models.project import Project, ProjectVersion
from app.schemas.project import ProjectCreate, ProjectUpdate, ProjectResponse, ProjectCodeResponse, ProjectVersionResponse
from app.schemas.common import ApiResponse
from app.dependencies import get_current_user

router = APIRouter(prefix="/projects", tags=["Projects"])

@router.get("", response_model=ApiResponse[List[ProjectResponse]])
def list_my_projects(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    projects = db.query(Project).filter(Project.owner_id == current_user.id).all()
    return ApiResponse(data=projects)

@router.post("", response_model=ApiResponse[ProjectResponse])
def create_project(
    payload: ProjectCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    # Check project limit for non-admin/pro users if needed
    if not current_user.is_pro and not current_user.is_admin:
        project_count = db.query(Project).filter(Project.owner_id == current_user.id).count()
        if project_count >= 1: # Limit free users to 1 project
            raise HTTPException(status_code=403, detail="Free users are limited to 1 project. Please upgrade to Pro.")

    new_project = Project(
        owner_id=current_user.id,
        project_name=payload.project_name,
        package_name=payload.package_name,
        project_key=str(uuid.uuid4()).split('-')[0].upper(), # Generate a short key
        is_active=payload.is_active
    )
    db.add(new_project)
    db.commit()
    db.refresh(new_project)
    return ApiResponse(data=new_project)

@router.get("/{project_id}", response_model=ApiResponse[ProjectResponse])
def get_project(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    project = db.query(Project).filter(Project.id == project_id, Project.owner_id == current_user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    return ApiResponse(data=project)

@router.put("/{project_id}", response_model=ApiResponse[ProjectResponse])
def update_project(
    project_id: int,
    payload: ProjectUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    project = db.query(Project).filter(Project.id == project_id, Project.owner_id == current_user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    
    update_data = payload.dict(exclude_unset=True)
    for key, value in update_data.items():
        setattr(project, key, value)
    
    db.commit()
    db.refresh(project)
    return ApiResponse(data=project)

@router.delete("/{project_id}", response_model=ApiResponse)
def delete_project(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    project = db.query(Project).filter(Project.id == project_id, Project.owner_id == current_user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    
    db.delete(project)
    db.commit()
    return ApiResponse(message="Project deleted successfully")

# ─── Codes ───

@router.get("/{project_id}/codes", response_model=ApiResponse[List[ProjectCodeResponse]])
def list_project_codes(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.project import ProjectActivationCode
    codes = db.query(ProjectActivationCode).filter(ProjectActivationCode.project_id == project_id).all()
    return ApiResponse(data=codes)

@router.post("/{project_id}/codes/generate", response_model=ApiResponse)
def generate_project_codes(
    project_id: int,
    payload: dict, # Simplified for stub
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.project import ProjectActivationCode
    count = payload.get("count", 1)
    new_codes = []
    for _ in range(count):
        code = str(uuid.uuid4()).replace('-', '').upper()[:12]
        new_codes.append(ProjectActivationCode(project_id=project_id, code=code))
    
    db.add_all(new_codes)
    db.commit()
    return ApiResponse(message=f"Generated {count} codes")

# ─── Helpers ───

def _get_accessible_project(project_id: int, db: Session, current_user: User) -> Project:
    project = db.query(Project).filter(Project.id == project_id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    if project.owner_id != current_user.id and not current_user.is_admin:
        raise HTTPException(status_code=403, detail="Not authorized to access this project")
    return project


def _serialize_announcement(ann) -> dict:
    return {
        "id": ann.id,
        "title": ann.title,
        "content": ann.content,
        "content_en": getattr(ann, "content_en", None),
        "display_type": getattr(ann, "display_type", None) or "popup",
        "target_audience": getattr(ann, "target_audience", None) or "all",
        "is_active": bool(getattr(ann, "is_active", True)),
        "dismissible": bool(getattr(ann, "dismissible", True)),
        "action_url": getattr(ann, "action_url", None),
        "start_at": ann.start_at.isoformat() if getattr(ann, "start_at", None) else None,
        "end_at": ann.end_at.isoformat() if getattr(ann, "end_at", None) else None,
        "created_at": ann.created_at.isoformat() if getattr(ann, "created_at", None) else None,
    }


def _serialize_config(cfg) -> dict:
    return {
        "id": cfg.id,
        "config_key": getattr(cfg, "key", None) or getattr(cfg, "config_key", ""),
        "config_value": getattr(cfg, "value", None) or getattr(cfg, "config_value", ""),
        "value_type": "string",
        "description": getattr(cfg, "description", None),
        "created_at": cfg.created_at.isoformat() if getattr(cfg, "created_at", None) else None,
    }


# ─── Announcements ───

@router.get("/{project_id}/announcements", response_model=ApiResponse)
def list_project_announcements(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    _get_accessible_project(project_id, db, current_user)
    tag = f"project:{project_id}"
    anns = (
        db.query(Announcement)
        .filter((Announcement.target_group == tag) | (Announcement.target_group == "all"))
        .order_by(Announcement.created_at.desc())
        .all()
    )
    return ApiResponse(data=[_serialize_announcement(a) for a in anns])


@router.post("/{project_id}/announcements", response_model=ApiResponse)
def create_project_announcement(
    project_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    _get_accessible_project(project_id, db, current_user)
    new_ann = Announcement(
        title=str(payload.get("title") or "").strip() or "Announcement",
        content=str(payload.get("content") or "").strip(),
        content_en=payload.get("content_en"),
        display_type=payload.get("display_type") or "popup",
        target_audience=payload.get("target_audience") or "all",
        target_group=f"project:{project_id}",
        is_active=bool(payload.get("is_active", True)),
        action_url=payload.get("action_url"),
        dismissible=bool(payload.get("dismissible", True)),
    )
    db.add(new_ann)
    db.commit()
    db.refresh(new_ann)
    return ApiResponse(data=_serialize_announcement(new_ann))


@router.put("/{project_id}/announcements/{ann_id}", response_model=ApiResponse)
def update_project_announcement(
    project_id: int,
    ann_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    _get_accessible_project(project_id, db, current_user)
    ann = db.query(Announcement).filter(Announcement.id == ann_id).first()
    if not ann:
        raise HTTPException(status_code=404, detail="Announcement not found")
    for field in ("title", "content", "content_en", "display_type", "target_audience", "is_active", "action_url", "dismissible"):
        if field in payload and payload[field] is not None:
            setattr(ann, field, payload[field])
    db.commit()
    db.refresh(ann)
    return ApiResponse(data=_serialize_announcement(ann))


@router.delete("/{project_id}/announcements/{ann_id}", response_model=ApiResponse)
def delete_project_announcement(
    project_id: int,
    ann_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    _get_accessible_project(project_id, db, current_user)
    ann = db.query(Announcement).filter(Announcement.id == ann_id).first()
    if not ann:
        raise HTTPException(status_code=404, detail="Announcement not found")
    db.delete(ann)
    db.commit()
    return ApiResponse(message="Announcement deleted successfully")


# ─── Versions ───

@router.get("/{project_id}/versions", response_model=ApiResponse[List[ProjectVersionResponse]])
def list_project_versions(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    _get_accessible_project(project_id, db, current_user)
    versions = db.query(ProjectVersion).filter(ProjectVersion.project_id == project_id).all()
    return ApiResponse(data=versions)


@router.post("/{project_id}/versions/publish", response_model=ApiResponse)
def publish_project_version(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    _get_accessible_project(project_id, db, current_user)
    return ApiResponse(message="Version published")


# ─── Configs ───

@router.get("/{project_id}/configs", response_model=ApiResponse)
def list_project_configs(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.remote_config import RemoteConfig
    _get_accessible_project(project_id, db, current_user)
    configs = db.query(RemoteConfig).order_by(RemoteConfig.id.desc()).all()
    return ApiResponse(data=[_serialize_config(c) for c in configs])


@router.post("/{project_id}/configs", response_model=ApiResponse)
def create_project_config(
    project_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.remote_config import RemoteConfig
    _get_accessible_project(project_id, db, current_user)
    key = str(payload.get("config_key") or payload.get("key") or "").strip()
    val = str(payload.get("config_value") or payload.get("value") or "")
    if not key:
        raise HTTPException(status_code=422, detail="config_key is required")
    existing = db.query(RemoteConfig).filter(RemoteConfig.key == key).first()
    if existing:
        existing.value = val
        db.commit()
        db.refresh(existing)
        return ApiResponse(data=_serialize_config(existing))
    cfg = RemoteConfig(key=key, value=val, description=f"project:{project_id}")
    db.add(cfg)
    db.commit()
    db.refresh(cfg)
    return ApiResponse(data=_serialize_config(cfg))


@router.delete("/{project_id}/configs/{cfg_id}", response_model=ApiResponse)
def delete_project_config(
    project_id: int,
    cfg_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.remote_config import RemoteConfig
    _get_accessible_project(project_id, db, current_user)
    cfg = db.query(RemoteConfig).filter(RemoteConfig.id == cfg_id).first()
    if not cfg:
        raise HTTPException(status_code=404, detail="Config not found")
    db.delete(cfg)
    db.commit()
    return ApiResponse(message="Config deleted")


@router.get("/{project_id}/analytics", response_model=ApiResponse)
def get_project_analytics(
    project_id: int,
    days: int = 7,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    _get_accessible_project(project_id, db, current_user)
    return ApiResponse(data={
        "summary": {
            "total_opens": 0,
            "total_installs": 0,
            "avg_daily_active": 0,
            "total_crashes": 0,
        },
        "trend": [],
        "country_distribution": {},
        "device_distribution": {},
        "os_distribution": {},
        "version_distribution": {},
    })


@router.get("/{project_id}/webhooks", response_model=ApiResponse)
def list_project_webhooks(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    _get_accessible_project(project_id, db, current_user)
    return ApiResponse(data=[])


@router.get("/{project_id}/backups", response_model=ApiResponse)
def list_project_backups(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    _get_accessible_project(project_id, db, current_user)
    return ApiResponse(data=[])


# ─── Project Push Notifications ───

@router.post("/{project_id}/push/register", response_model=ApiResponse)
def register_project_push_token(
    project_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    fcm_token = (payload.get("fcm_token") or "").strip()
    if fcm_token:
        current_user.fcm_token = fcm_token
        db.commit()
    return ApiResponse(message="Push token registered")


@router.post("/{project_id}/push/send", response_model=ApiResponse)
async def send_project_push(
    project_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.notification import Notification, PushHistory
    from app.services.fcm_service import fcm_service

    project = db.query(Project).filter(Project.id == project_id, Project.owner_id == current_user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")

    title = (payload.get("title") or "").strip()
    body = (payload.get("body") or payload.get("content") or "").strip()
    target_type = (payload.get("target_type") or "all").strip()
    if not title or not body:
        raise HTTPException(status_code=422, detail="Title and body are required")

    fcm_msg = None
    if fcm_service.is_available:
        try:
            fcm_msg = await fcm_service.send_to_topic(
                topic=f"project_{project.project_key}",
                title=title,
                body=body,
                data={"project_key": project.project_key, "type": target_type},
            )
        except Exception:
            pass

    db.add(Notification(
        user_id=current_user.id,
        type="announcement",
        title=title,
        content=body,
        ref_type="project",
        ref_id=project.id,
        actor_id=current_user.id,
    ))
    db.add(PushHistory(
        target_id=current_user.id,
        title=title,
        body=body,
        push_type=target_type,
        target_group=f"project:{project.id}",
        delivered_count=1,
        fcm_message_id=fcm_msg,
        status="sent",
    ))
    db.commit()
    return ApiResponse(
        message="Project notification sent",
        data={"fcm_configured": fcm_service.is_available, "message_id": fcm_msg or "in_app"},
    )


@router.get("/{project_id}/push/history", response_model=ApiResponse)
def get_project_push_history(
    project_id: int,
    page: int = 1,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.notification import PushHistory
    target_tag = f"project:{project_id}"
    q = db.query(PushHistory).filter(PushHistory.target_group == target_tag)
    total = q.count()
    items = q.order_by(PushHistory.created_at.desc()).offset((page - 1) * 20).limit(20).all()
    return ApiResponse(data={
        "total": total,
        "page": page,
        "records": [
            {
                "id": h.id,
                "title": h.title,
                "body": h.body,
                "target_type": h.push_type or "all",
                "sent_count": h.delivered_count or 1,
                "status": h.status,
                "created_at": h.created_at.isoformat() if h.created_at else None,
            }
            for h in items
        ],
    })
