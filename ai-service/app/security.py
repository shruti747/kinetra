from __future__ import annotations

import hmac
from fastapi import Depends, Header, HTTPException, status

from app.config import Settings, load_settings


def get_settings() -> Settings:
    return load_settings()


def verify_internal_service_token(
    x_internal_token: str | None = Header(default=None, alias="X-Internal-Service-Token"),
    settings: Settings = Depends(get_settings),
) -> None:
    """
    Validates PHP-to-Python internal service authentication using constant-time comparison.
    Never exposes expected secrets in error responses.
    """
    expected = settings.internal_service_token.strip()
    if not expected:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Internal AI service authentication is not configured.",
        )

    provided = (x_internal_token or "").strip()
    if not provided or not hmac.compare_digest(provided, expected):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Unauthorized internal AI service request.",
        )
