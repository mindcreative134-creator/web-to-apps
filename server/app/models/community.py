"""Community, Social, Post, Vote, Favorite, Activity & Team ORM models."""
from sqlalchemy import (
    Boolean, Column, DateTime, ForeignKey, Integer, String, Text, UniqueConstraint, func
)
from sqlalchemy.orm import relationship
from app.database import Base


class ModuleVote(Base):
    __tablename__ = "module_votes"
    id = Column(Integer, primary_key=True, autoincrement=True)
    module_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    vote_type = Column(String(20), default="up")  # up | down
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("module_id", "user_id", name="uq_module_vote_user"),)


class ModuleLike(Base):
    __tablename__ = "module_likes"
    id = Column(Integer, primary_key=True, autoincrement=True)
    module_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("module_id", "user_id", name="uq_module_like_user"),)


class ModuleFavorite(Base):
    __tablename__ = "module_favorites"
    id = Column(Integer, primary_key=True, autoincrement=True)
    module_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("module_id", "user_id", name="uq_module_fav_user"),)


class UserFollow(Base):
    __tablename__ = "user_follows"
    id = Column(Integer, primary_key=True, autoincrement=True)
    follower_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    following_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("follower_id", "following_id", name="uq_user_follow"),)


class CommunityPost(Base):
    __tablename__ = "community_posts"
    id = Column(Integer, primary_key=True, autoincrement=True)
    author_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    post_type = Column(String(40), default="discussion", index=True)  # showcase, tutorial, question, discussion
    title = Column(String(200), nullable=True)
    content = Column(Text, nullable=False)
    tags_json = Column(Text, default="[]")
    media_json = Column(Text, default="[]")
    app_links_json = Column(Text, default="[]")
    app_name = Column(String(120), nullable=True)
    app_icon_url = Column(String(500), nullable=True)
    source_type = Column(String(50), nullable=True)
    source_url = Column(String(500), nullable=True)
    project_recipe = Column(Text, nullable=True)
    difficulty = Column(String(40), nullable=True)
    steps_json = Column(Text, nullable=True)
    like_count = Column(Integer, default=0)
    share_count = Column(Integer, default=0)
    comment_count = Column(Integer, default=0)
    view_count = Column(Integer, default=0)
    recipe_import_count = Column(Integer, default=0)
    is_featured = Column(Boolean, default=False)
    is_resolved = Column(Boolean, nullable=True)
    is_deleted = Column(Boolean, default=False)
    created_at = Column(DateTime, default=func.now(), index=True)
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now())

    author = relationship("User")


class PostComment(Base):
    __tablename__ = "post_comments"
    id = Column(Integer, primary_key=True, autoincrement=True)
    post_id = Column(Integer, ForeignKey("community_posts.id", ondelete="CASCADE"), nullable=False, index=True)
    author_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    parent_id = Column(Integer, nullable=True)
    content = Column(Text, nullable=False)
    like_count = Column(Integer, default=0)
    is_deleted = Column(Boolean, default=False)
    created_at = Column(DateTime, default=func.now())

    author = relationship("User")


class PostLike(Base):
    __tablename__ = "post_likes"
    id = Column(Integer, primary_key=True, autoincrement=True)
    post_id = Column(Integer, ForeignKey("community_posts.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("post_id", "user_id", name="uq_post_like_user"),)


class PostBookmark(Base):
    __tablename__ = "post_bookmarks"
    id = Column(Integer, primary_key=True, autoincrement=True)
    post_id = Column(Integer, ForeignKey("community_posts.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("post_id", "user_id", name="uq_post_bookmark_user"),)


class CommentLike(Base):
    __tablename__ = "comment_likes"
    id = Column(Integer, primary_key=True, autoincrement=True)
    comment_id = Column(Integer, ForeignKey("post_comments.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    created_at = Column(DateTime, default=func.now())

    __table_args__ = (UniqueConstraint("comment_id", "user_id", name="uq_comment_like_user"),)


class PostReport(Base):
    __tablename__ = "post_reports"
    id = Column(Integer, primary_key=True, autoincrement=True)
    post_id = Column(Integer, ForeignKey("community_posts.id", ondelete="CASCADE"), nullable=False, index=True)
    reporter_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    reason = Column(String(200), nullable=False)
    details = Column(Text, nullable=True)
    status = Column(String(50), default="pending")
    created_at = Column(DateTime, default=func.now())


class Team(Base):
    __tablename__ = "teams"
    id = Column(Integer, primary_key=True, autoincrement=True)
    name = Column(String(100), nullable=False)
    description = Column(Text, nullable=True)
    avatar_url = Column(String(500), nullable=True)
    owner_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    is_public = Column(Boolean, default=True)
    created_at = Column(DateTime, default=func.now())
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now())

    owner = relationship("User")


class TeamMember(Base):
    __tablename__ = "team_members"
    id = Column(Integer, primary_key=True, autoincrement=True)
    team_id = Column(Integer, ForeignKey("teams.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    role = Column(String(40), default="viewer")  # owner, admin, editor, viewer
    contribution = Column(Integer, default=0)
    created_at = Column(DateTime, default=func.now())

    user = relationship("User")
    __table_args__ = (UniqueConstraint("team_id", "user_id", name="uq_team_member_user"),)


class TeamJoinRequest(Base):
    __tablename__ = "team_join_requests"
    id = Column(Integer, primary_key=True, autoincrement=True)
    team_id = Column(Integer, ForeignKey("teams.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    message = Column(Text, nullable=True)
    status = Column(String(30), default="pending")  # pending, approved, rejected
    created_at = Column(DateTime, default=func.now())
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now())

    user = relationship("User")


class ModuleTeamContributor(Base):
    __tablename__ = "module_team_contributors"
    id = Column(Integer, primary_key=True, autoincrement=True)
    module_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    team_id = Column(Integer, ForeignKey("teams.id", ondelete="CASCADE"), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True)
    contributor_role = Column(String(60), default="member")
    contribution_points = Column(Integer, default=0)
    description = Column(Text, nullable=True)
    created_at = Column(DateTime, default=func.now())

    user = relationship("User")


class StoreAppActivationConfig(Base):
    __tablename__ = "store_app_activation_configs"
    app_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), primary_key=True)
    enabled = Column(Boolean, default=False)
    device_binding_enabled = Column(Boolean, default=False)
    max_devices_per_code = Column(Integer, default=1)


class StoreAppActivationCode(Base):
    __tablename__ = "store_app_activation_codes"
    id = Column(Integer, primary_key=True, autoincrement=True)
    app_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    code = Column(String(100), nullable=False)
    is_used = Column(Boolean, default=False)
    used_by_device_id = Column(String(120), nullable=True)
    used_by_user_id = Column(String(120), nullable=True)
    used_at = Column(DateTime, nullable=True)
    expires_at = Column(DateTime, nullable=True)
    max_uses = Column(Integer, default=1)
    current_uses = Column(Integer, default=0)
    created_at = Column(DateTime, default=func.now())


class StoreAppAnnouncement(Base):
    __tablename__ = "store_app_announcements"
    id = Column(Integer, primary_key=True, autoincrement=True)
    app_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, index=True)
    title = Column(String(200), nullable=False)
    content = Column(Text, nullable=False)
    type = Column(String(50), default="info")
    is_active = Column(Boolean, default=True)
    is_pinned = Column(Boolean, default=False)
    expires_at = Column(DateTime, nullable=True)
    view_count = Column(Integer, default=0)
    created_at = Column(DateTime, default=func.now())


class StoreAppUpdateConfig(Base):
    __tablename__ = "store_app_update_configs"
    id = Column(Integer, primary_key=True, autoincrement=True)
    app_id = Column(Integer, ForeignKey("store_modules.id", ondelete="CASCADE"), nullable=False, unique=True)
    latest_version_name = Column(String(50), default="")
    latest_version_code = Column(Integer, default=0)
    update_title = Column(String(200), default="")
    update_content = Column(Text, default="")
    apk_url = Column(String(500), nullable=True)
    is_force_update = Column(Boolean, default=False)
    min_version_code = Column(Integer, default=0)
    template_id = Column(String(50), default="simple")
    is_active = Column(Boolean, default=True)
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now())


class AppTelemetryDevice(Base):
    __tablename__ = "app_telemetry_devices"
    id = Column(Integer, primary_key=True, autoincrement=True)
    device_id = Column(String(120), unique=True, nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="SET NULL"), nullable=True, index=True)
    user_email = Column(String(255), nullable=True)
    device_model = Column(String(120), nullable=True)
    os_version = Column(String(60), nullable=True)
    app_version = Column(String(60), nullable=True)
    fcm_token = Column(String(300), nullable=True)
    first_install_at = Column(DateTime, default=func.now(), index=True)
    last_open_at = Column(DateTime, default=func.now(), index=True)
    last_seen_at = Column(DateTime, default=func.now(), index=True)
    open_count = Column(Integer, default=1)
    total_active_seconds = Column(Integer, default=0)
    current_screen = Column(String(100), nullable=True)
    last_action = Column(String(120), nullable=True)
    is_uninstalled = Column(Boolean, default=False, index=True)
    uninstalled_at = Column(DateTime, nullable=True)


class AppTelemetryEvent(Base):
    __tablename__ = "app_telemetry_events"
    id = Column(Integer, primary_key=True, autoincrement=True)
    device_id = Column(String(120), nullable=False, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="SET NULL"), nullable=True, index=True)
    user_email = Column(String(255), nullable=True)
    event_name = Column(String(80), nullable=False, index=True)
    screen_name = Column(String(100), nullable=True)
    app_version = Column(String(60), nullable=True)
    metadata_json = Column(Text, nullable=True)
    created_at = Column(DateTime, default=func.now(), index=True)
