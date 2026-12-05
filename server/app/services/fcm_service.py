"""Firebase Cloud Messaging service wrapper."""
import json
import logging
import os
from typing import Optional

logger = logging.getLogger(__name__)


class FCMService:
    """Wrapper around firebase-admin messaging with graceful unconfigured fallback."""

    def __init__(self):
        self._app = None
        self._initialized = False
        self._messaging = None

    def _ensure_initialized(self) -> bool:
        if self._initialized:
            return self._messaging is not None
        self._initialized = True

        creds_json = os.getenv("FIREBASE_SERVICE_ACCOUNT_JSON", "").strip()
        creds_path = os.getenv("GOOGLE_APPLICATION_CREDENTIALS", "").strip()
        if not creds_json and not (creds_path and os.path.exists(creds_path)):
            return False

        try:
            import firebase_admin
            from firebase_admin import credentials, messaging

            if not firebase_admin._apps:
                if creds_json:
                    cred = credentials.Certificate(json.loads(creds_json))
                else:
                    cred = credentials.Certificate(creds_path)
                self._app = firebase_admin.initialize_app(cred)
            else:
                self._app = firebase_admin.get_app()
            self._messaging = messaging
            return True
        except Exception as exc:
            logger.warning("FCM initialization unavailable: %s", exc)
            self._messaging = None
            return False

    @property
    def is_available(self) -> bool:
        return self._ensure_initialized()

    async def send_to_topic(
        self,
        topic: str,
        title: str,
        body: str,
        data: Optional[dict] = None,
    ) -> Optional[str]:
        if not self._ensure_initialized():
            return None
        try:
            str_data = {str(k): str(v) for k, v in (data or {}).items()}
            message = self._messaging.Message(
                notification=self._messaging.Notification(title=title, body=body),
                data=str_data,
                topic=topic,
            )
            return self._messaging.send(message)
        except Exception as exc:
            logger.error("FCM send_to_topic failed: %s", exc)
            return None

    async def send_push(
        self,
        token: str,
        title: str,
        body: str,
        data: Optional[dict] = None,
    ) -> Optional[str]:
        if not self._ensure_initialized():
            return None
        try:
            str_data = {str(k): str(v) for k, v in (data or {}).items()}
            message = self._messaging.Message(
                notification=self._messaging.Notification(title=title, body=body),
                data=str_data,
                token=token,
            )
            return self._messaging.send(message)
        except Exception as exc:
            logger.error("FCM send_push failed: %s", exc)
            return None


fcm_service = FCMService()
