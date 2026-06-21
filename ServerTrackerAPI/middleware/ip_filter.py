from __future__ import annotations

from ipaddress import ip_address, ip_network

from fastapi import Request
from fastapi.responses import JSONResponse
from starlette.middleware.base import BaseHTTPMiddleware, RequestResponseEndpoint
from starlette.responses import Response


class IPFilterMiddleware(BaseHTTPMiddleware):
    def __init__(self, app, allowed_ips: list[str]):
        super().__init__(app)
        self.allowed_networks = [ip_network(ip, strict=False) for ip in allowed_ips]

    async def dispatch(self, request: Request, call_next: RequestResponseEndpoint) -> Response:
        if not self.allowed_networks:
            return await call_next(request)

        client_ip = ip_address(request.client.host)
        for network in self.allowed_networks:
            if client_ip in network:
                return await call_next(request)

        return JSONResponse(
            status_code=403,
            content={"detail": f"IP {client_ip} is not allowed", "error_code": "IP_FORBIDDEN"},
        )
