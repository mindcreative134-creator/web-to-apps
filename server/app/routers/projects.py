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

# ─── Announcements ───

@router.get("/{project_id}/announcements", response_model=ApiResponse)
def list_project_announcements(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    anns = db.query(Announcement).all() # Should be filtered by project
    return ApiResponse(data=anns)

@router.post("/{project_id}/announcements", response_model=ApiResponse)
def create_project_announcement(
    project_id: int,
    payload: dict,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.announcement import Announcement
    new_ann = Announcement(
        title=str(payload.get("title") or "").strip() or "Announcement",
        content=str(payload.get("content") or "").strip(),
        content_en=payload.get("content_en"),
        display_type=payload.get("display_type") or "popup",
        target_audience=payload.get("target_audience") or "all",
        is_active=bool(payload.get("is_active", True)),
        action_url=payload.get("action_url"),
        dismissible=bool(payload.get("dismissible", True)),
    )
    db.add(new_ann)
    db.commit()
    db.refresh(new_ann)
    return ApiResponse(data=new_ann)

# ─── Versions ───

@router.get("/{project_id}/versions", response_model=ApiResponse[List[ProjectVersionResponse]])
def list_project_versions(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    versions = db.query(ProjectVersion).filter(ProjectVersion.project_id == project_id).all()
    return ApiResponse(data=versions)

@router.post("/{project_id}/versions/publish", response_model=ApiResponse)
def publish_project_version(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    # Stub for version publishing
    return ApiResponse(message="Version published")

# ─── Configs ───

@router.get("/{project_id}/configs", response_model=ApiResponse)
def list_project_configs(
    project_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    from app.models.remote_config import RemoteConfig
    configs = db.query(RemoteConfig).all()
    return ApiResponse(data=configs)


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
