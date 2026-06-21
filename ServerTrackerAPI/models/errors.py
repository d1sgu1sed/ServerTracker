from __future__ import annotations

from pydantic import BaseModel


class ErrorResponse(BaseModel):
    detail: str
    error_code: str


UNAUTHORIZED = ErrorResponse(detail="Invalid or expired token", error_code="UNAUTHORIZED")
FORBIDDEN = ErrorResponse(detail="Access denied", error_code="FORBIDDEN")
NOT_FOUND = ErrorResponse(detail="Resource not found", error_code="NOT_FOUND")
DOCKER_UNAVAILABLE = ErrorResponse(detail="Docker daemon is not available", error_code="DOCKER_UNAVAILABLE")
