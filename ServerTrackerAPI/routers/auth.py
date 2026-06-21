from __future__ import annotations

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, HTTPException, status
from jose import JWTError, jwt
from passlib.hash import bcrypt

from config import load_config
from models.schemas import (
    AccessTokenResponse,
    ActionResponse,
    LoginRequest,
    LogoutRequest,
    RefreshRequest,
    TokenResponse,
)

router = APIRouter()
config = load_config()

ACCESS_TOKEN_TTL = timedelta(hours=24)
REFRESH_TOKEN_TTL = timedelta(days=30)
ALGORITHM = "HS256"

_revoked_refresh_tokens: set[str] = set()

_password_hash: str | None = None


def _get_password_hash() -> str:
    global _password_hash
    if _password_hash is None:
        _password_hash = bcrypt.hash(config.secret_key)
    return _password_hash


def _create_token(token_type: str, ttl: timedelta) -> str:
    now = datetime.now(timezone.utc)
    payload = {
        "sub": "user",
        "type": token_type,
        "iat": now,
        "exp": now + ttl,
    }
    return jwt.encode(payload, config.secret_key, algorithm=ALGORITHM)


@router.post("/login", response_model=TokenResponse)
async def login(body: LoginRequest):
    if body.password != config.secret_key:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid password",
        )

    return TokenResponse(
        access_token=_create_token("access", ACCESS_TOKEN_TTL),
        refresh_token=_create_token("refresh", REFRESH_TOKEN_TTL),
        expires_in=int(ACCESS_TOKEN_TTL.total_seconds()),
    )


@router.post("/refresh", response_model=AccessTokenResponse)
async def refresh(body: RefreshRequest):
    if body.refresh_token in _revoked_refresh_tokens:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token has been revoked",
        )

    try:
        payload = jwt.decode(body.refresh_token, config.secret_key, algorithms=[ALGORITHM])
    except JWTError:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired refresh token",
        )

    if payload.get("type") != "refresh":
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid token type",
        )

    return AccessTokenResponse(
        access_token=_create_token("access", ACCESS_TOKEN_TTL),
        expires_in=int(ACCESS_TOKEN_TTL.total_seconds()),
    )


@router.post("/logout", response_model=ActionResponse)
async def logout(body: LogoutRequest):
    _revoked_refresh_tokens.add(body.refresh_token)
    return ActionResponse(detail="Token revoked")
