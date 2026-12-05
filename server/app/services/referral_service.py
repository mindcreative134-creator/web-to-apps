"""
Refer & Earn service: unique referral code generation, Pro/Ultra reward grants,
milestone bonuses, and anti-abuse validation.
"""
import secrets
from datetime import datetime, timedelta
from typing import Optional
from fastapi import HTTPException
from sqlalchemy.orm import Session

from app.models.user import User
from app.models.activation_code import ProTransaction

INVITEE_BONUS_DAYS = 7
REFERRER_PER_INVITE_DAYS = 15

REFERRAL_TIERS = [
    {
        "invites_required": 1,
        "title": "Per Friend Joined",
        "reward_days": 15,
        "plan": "pro",
        "description": "You get +15 Days Pro and your friend gets +7 Days Pro immediately.",
    },
    {
        "invites_required": 3,
        "title": "Silver Promoter",
        "reward_days": 30,
        "plan": "pro",
        "description": "Bonus +30 Days Pro unlocked automatically when 3 friends join.",
    },
    {
        "invites_required": 10,
        "title": "Ultra Partner",
        "reward_days": 90,
        "plan": "ultra",
        "description": "Upgrades your account to Ultra +90 Days when 10 friends join.",
    },
]

_CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"


def _generate_unique_code(db: Session) -> str:
    for _ in range(16):
        suffix = "".join(secrets.choice(_CODE_ALPHABET) for _ in range(5))
        candidate = f"WTA{suffix}"
        exists = db.query(User.id).filter(User.referral_code == candidate).first()
        if not exists:
            return candidate
    return f"WTA{secrets.token_hex(4).upper()}"


def ensure_referral_code(user: User, db: Session, commit: bool = True) -> str:
    if user.referral_code and user.referral_code.strip():
        return user.referral_code.strip().upper()
    code = _generate_unique_code(db)
    user.referral_code = code
    if commit:
        db.commit()
        db.refresh(user)
    return code


def grant_pro_days(
    user: User,
    days: int,
    db: Session,
    plan_tier: str = "pro",
    tx_type: str = "referral_reward",
    note: str = "",
) -> None:
    if days <= 0:
        return
    now = datetime.utcnow()
    current_plan = (user.pro_plan or "free").lower()
    is_lifetime = "lifetime" in current_plan

    if not user.pro_since:
        user.pro_since = now
    user.is_pro = True

    if not is_lifetime:
        base_dt = user.pro_expires_at if (user.pro_expires_at and user.pro_expires_at > now) else now
        user.pro_expires_at = base_dt + timedelta(days=days)
        if plan_tier == "ultra":
            if not current_plan.startswith("ultra"):
                user.pro_plan = "ultra_monthly"
        elif current_plan == "free" or not current_plan:
            user.pro_plan = "pro_monthly"

    user.referral_reward_days = (user.referral_reward_days or 0) + days
    tx = ProTransaction(
        user_id=user.id,
        type=tx_type,
        plan_type=user.pro_plan or "pro_monthly",
        pro_start=now,
        note=note or f"+{days} days referral reward",
    )
    db.add(tx)


def apply_referral_code(invitee: User, raw_code: str, db: Session) -> dict:
    code = (raw_code or "").strip().upper()
    if not code:
        raise HTTPException(status_code=400, detail="Please enter a referral code")

    if invitee.referred_by is not None:
        raise HTTPException(status_code=400, detail="You have already claimed a referral reward")

    ensure_referral_code(invitee, db, commit=False)
    if invitee.referral_code == code:
        raise HTTPException(status_code=400, detail="You cannot use your own referral code")

    referrer = db.query(User).filter(User.referral_code == code).first()
    if not referrer:
        raise HTTPException(status_code=404, detail="Invalid referral code. Please check and try again.")
    if referrer.id == invitee.id:
        raise HTTPException(status_code=400, detail="You cannot use your own referral code")

    invitee.referred_by = referrer.id
    grant_pro_days(
        invitee,
        INVITEE_BONUS_DAYS,
        db,
        plan_tier="pro",
        tx_type="referral_invitee_bonus",
        note=f"Joined via referral code {code} (+{INVITEE_BONUS_DAYS} days Pro)",
    )

    new_count = (referrer.referral_count or 0) + 1
    referrer.referral_count = new_count
    referrer_total_granted = REFERRER_PER_INVITE_DAYS
    grant_pro_days(
        referrer,
        REFERRER_PER_INVITE_DAYS,
        db,
        plan_tier="pro",
        tx_type="referral_bonus",
        note=f"Referral #{new_count} joined (+{REFERRER_PER_INVITE_DAYS} days Pro)",
    )

    milestone_unlocked: Optional[str] = None
    if new_count == 3:
        grant_pro_days(
            referrer,
            30,
            db,
            plan_tier="pro",
            tx_type="referral_milestone_3",
            note="Silver Promoter milestone (3 referrals): +30 days Pro",
        )
        referrer_total_granted += 30
        milestone_unlocked = "Silver Promoter (+30 Days Pro)"
    elif new_count == 10:
        grant_pro_days(
            referrer,
            90,
            db,
            plan_tier="ultra",
            tx_type="referral_milestone_10",
            note="Ultra Partner milestone (10 referrals): +90 days Ultra",
        )
        referrer_total_granted += 90
        milestone_unlocked = "Ultra Partner (+90 Days Ultra)"

    db.commit()
    db.refresh(invitee)
    db.refresh(referrer)

    return {
        "invitee_days": INVITEE_BONUS_DAYS,
        "referrer_days": referrer_total_granted,
        "milestone_unlocked": milestone_unlocked,
        "message": f"Referral applied! You unlocked +{INVITEE_BONUS_DAYS} Days Pro.",
    }


def _mask_username(name: str) -> str:
    if len(name) <= 2:
        return name[0] + "*" if name else "user"
    return name[:2] + ("*" * min(4, len(name) - 2)) + name[-1:]


def get_referral_summary(user: User, db: Session) -> dict:
    code = ensure_referral_code(user, db, commit=True)
    count = user.referral_count or 0
    reward_days = user.referral_reward_days or 0

    if count < 3:
        next_target = 3
        next_reward_label = "Silver Promoter (+30 Days Pro)"
    elif count < 10:
        next_target = 10
        next_reward_label = "Ultra Partner (+90 Days Ultra)"
    else:
        next_target = count
        next_reward_label = "Max Tier Unlocked (Ultra Partner)"

    invited_users = (
        db.query(User)
        .filter(User.referred_by == user.id)
        .order_by(User.created_at.desc())
        .limit(20)
        .all()
    )
    history = [
        {
            "username": _mask_username(u.username or "user"),
            "joined_at": u.created_at.isoformat() if u.created_at else None,
            "bonus_days": REFERRER_PER_INVITE_DAYS,
        }
        for u in invited_users
    ]

    return {
        "referral_code": code,
        "referral_count": count,
        "referral_reward_days": reward_days,
        "has_claimed_referral": user.referred_by is not None,
        "invitee_bonus_days": INVITEE_BONUS_DAYS,
        "referrer_bonus_days": REFERRER_PER_INVITE_DAYS,
        "next_milestone_target": next_target,
        "next_milestone_reward": next_reward_label,
        "tiers": REFERRAL_TIERS,
        "history": history,
    }
