from __future__ import annotations

import sys

import structlog
import uvicorn
from fastapi import FastAPI

from config import load_config
from middleware.auth_middleware import init_auth
from middleware.ip_filter import IPFilterMiddleware
from routers import auth, docker, system, websocket

config = load_config()

structlog.configure(
    processors=[
        structlog.processors.TimeStamper(fmt="iso"),
        structlog.processors.add_log_level,
        structlog.processors.JSONRenderer(),
    ],
    wrapper_class=structlog.BoundLogger,
    context_class=dict,
    logger_factory=structlog.PrintLoggerFactory(),
)
log = structlog.get_logger()

app = FastAPI(
    title="ServerTrackerAPI",
    description=f"Agent for {config.server_name}",
    version="1.0.0",
)

init_auth(config)

if config.allowed_ips:
    app.add_middleware(IPFilterMiddleware, allowed_ips=config.allowed_ips)

app.include_router(auth.router, prefix="/auth", tags=["auth"])
app.include_router(system.router, prefix="/system", tags=["system"])
app.include_router(docker.router, prefix="/docker", tags=["docker"])
app.include_router(websocket.router, prefix="/ws", tags=["websocket"])


@app.get("/health")
async def health():
    return {"status": "ok", "server_name": config.server_name}


def main():
    ssl_kwargs = {}
    if config.tls.cert and config.tls.key:
        from pathlib import Path

        if Path(config.tls.cert).exists() and Path(config.tls.key).exists():
            ssl_kwargs["ssl_certfile"] = config.tls.cert
            ssl_kwargs["ssl_keyfile"] = config.tls.key
        else:
            log.warning("tls_certs_not_found", cert=config.tls.cert, key=config.tls.key)

    log.info("starting_server", server_name=config.server_name, port=config.agent_port)

    uvicorn.run(
        "main:app",
        host="0.0.0.0",
        port=config.agent_port,
        log_level=config.log_level,
        **ssl_kwargs,
    )


if __name__ == "__main__":
    main()
