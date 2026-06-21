from __future__ import annotations

from fastapi import APIRouter, Depends

from middleware.auth_middleware import get_current_user
from models.schemas import SystemInfoResponse
from services.metrics import collect_system_info

router = APIRouter()


@router.get("/info", response_model=SystemInfoResponse)
async def system_info(_user: str = Depends(get_current_user)):
    return collect_system_info()
