from __future__ import annotations

import asyncio
from datetime import datetime, timezone

import structlog
from fastapi import APIRouter, Query, WebSocket, WebSocketDisconnect
from jose import JWTError, jwt

from config import load_config
from services.docker_service import get_container_logs
from services.metrics import collect_system_info

router = APIRouter()
config = load_config()
log = structlog.get_logger()

WS_CLOSE_AUTH_FAILED = 4401


def _verify_ws_token(token: str) -> bool:
    try:
        payload = jwt.decode(token, config.secret_key, algorithms=["HS256"])
        return payload.get("type") == "access"
    except JWTError:
        return False


@router.websocket("/metrics")
async def ws_metrics(websocket: WebSocket, token: str = Query(...)):
    if not _verify_ws_token(token):
        await websocket.close(code=WS_CLOSE_AUTH_FAILED)
        return

    await websocket.accept()
    log.info("ws_metrics_connected", client=str(websocket.client))

    try:
        while True:
            info = collect_system_info()
            await websocket.send_json({
                "type": "metrics",
                "timestamp": datetime.now(timezone.utc).isoformat(),
                "data": info.model_dump(),
            })
            await asyncio.sleep(config.metrics.ws_interval_sec)
    except WebSocketDisconnect:
        log.info("ws_metrics_disconnected", client=str(websocket.client))
    except Exception as e:
        log.error("ws_metrics_error", error=str(e))
        await websocket.close(code=1011)


@router.websocket("/logs/{source_id}")
async def ws_logs(websocket: WebSocket, source_id: str, token: str = Query(...)):
    if not _verify_ws_token(token):
        await websocket.close(code=WS_CLOSE_AUTH_FAILED)
        return

    await websocket.accept()
    log.info("ws_logs_connected", source_id=source_id, client=str(websocket.client))

    last_line_count = 0
    try:
        while True:
            try:
                result = get_container_logs(source_id, lines=50)
                current_lines = result.logs

                if len(current_lines) > last_line_count:
                    new_lines = current_lines[last_line_count:]
                    for line in new_lines:
                        await websocket.send_json({
                            "type": "log",
                            "timestamp": datetime.now(timezone.utc).isoformat(),
                            "line": line,
                        })
                    last_line_count = len(current_lines)

            except Exception as e:
                await websocket.send_json({
                    "type": "error",
                    "timestamp": datetime.now(timezone.utc).isoformat(),
                    "line": f"Error reading logs: {e}",
                })

            await asyncio.sleep(2)
    except WebSocketDisconnect:
        log.info("ws_logs_disconnected", source_id=source_id, client=str(websocket.client))
    except Exception as e:
        log.error("ws_logs_error", source_id=source_id, error=str(e))
        await websocket.close(code=1011)
