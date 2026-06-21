from __future__ import annotations

from docker.errors import DockerException, NotFound
from fastapi import APIRouter, Depends, HTTPException, Query, status

from middleware.auth_middleware import get_current_user
from models.schemas import (
    ActionResponse,
    ContainerDetail,
    ContainerLogs,
    ContainerStats,
    PaginatedContainers,
)
from services import docker_service

router = APIRouter()


def _handle_docker_error(e: Exception):
    if isinstance(e, NotFound):
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Container not found")
    if isinstance(e, DockerException):
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="Docker daemon is not available")
    raise HTTPException(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, detail=str(e))


@router.get("/containers", response_model=PaginatedContainers)
async def list_containers(
    status_filter: str | None = Query(None, alias="status"),
    search: str | None = Query(None),
    limit: int = Query(50, ge=1, le=200),
    offset: int = Query(0, ge=0),
    _user: str = Depends(get_current_user),
):
    try:
        return docker_service.list_containers(status_filter, search, limit, offset)
    except Exception as e:
        _handle_docker_error(e)


@router.get("/containers/{container_id}", response_model=ContainerDetail)
async def get_container(
    container_id: str,
    _user: str = Depends(get_current_user),
):
    try:
        return docker_service.get_container(container_id)
    except Exception as e:
        _handle_docker_error(e)


@router.post("/containers/{container_id}/start", response_model=ActionResponse)
async def start_container(
    container_id: str,
    _user: str = Depends(get_current_user),
):
    try:
        docker_service.start_container(container_id)
        return ActionResponse(detail="Container start successful")
    except Exception as e:
        _handle_docker_error(e)


@router.post("/containers/{container_id}/stop", response_model=ActionResponse)
async def stop_container(
    container_id: str,
    _user: str = Depends(get_current_user),
):
    try:
        docker_service.stop_container(container_id)
        return ActionResponse(detail="Container stop successful")
    except Exception as e:
        _handle_docker_error(e)


@router.post("/containers/{container_id}/restart", response_model=ActionResponse)
async def restart_container(
    container_id: str,
    _user: str = Depends(get_current_user),
):
    try:
        docker_service.restart_container(container_id)
        return ActionResponse(detail="Container restart successful")
    except Exception as e:
        _handle_docker_error(e)


@router.get("/containers/{container_id}/logs", response_model=ContainerLogs)
async def get_container_logs(
    container_id: str,
    lines: int = Query(100, ge=1, le=5000),
    since: str | None = Query(None),
    _user: str = Depends(get_current_user),
):
    try:
        return docker_service.get_container_logs(container_id, lines, since)
    except Exception as e:
        _handle_docker_error(e)


@router.get("/containers/{container_id}/stats", response_model=ContainerStats)
async def get_container_stats(
    container_id: str,
    _user: str = Depends(get_current_user),
):
    try:
        return docker_service.get_container_stats(container_id)
    except Exception as e:
        _handle_docker_error(e)
