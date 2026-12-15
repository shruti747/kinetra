from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

from dotenv import load_dotenv

_SERVICE_ROOT = Path(__file__).resolve().parent.parent
load_dotenv(_SERVICE_ROOT / ".env", override=False)


@dataclass(frozen=True)
class Settings:
    app_name: str
    app_env: str
    engine_model: str
    internal_service_token: str
    cache_ttl_minutes: int

    @property
    def is_internal_auth_configured(self) -> bool:
        tok = self.internal_service_token.strip()
        return bool(tok) and tok != "replace-with-strong-shared-internal-secret"


def load_settings() -> Settings:
    return Settings(
        app_name="KINETRA Local Python AI Fitness Intelligence",
        app_env=os.getenv("APP_ENV", "development").strip() or "development",
        engine_model=os.getenv("AI_ENGINE_MODEL", "kinetra-python-ml-v1").strip()
        or "kinetra-python-ml-v1",
        internal_service_token=os.getenv("AI_SERVICE_INTERNAL_TOKEN", "").strip(),
        cache_ttl_minutes=max(1, int(os.getenv("AI_CACHE_TTL_MINUTES", "360"))),
    )
