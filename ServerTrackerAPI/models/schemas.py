from __future__ import annotations

from pydantic import BaseModel, Field


class LoginRequest(BaseModel):
    password: str


class TokenResponse(BaseModel):
    access_token: str
    refresh_token: str
    expires_in: int = 86400


class RefreshRequest(BaseModel):
    refresh_token: str


class AccessTokenResponse(BaseModel):
    access_token: str
    expires_in: int = 86400


class LogoutRequest(BaseModel):
    refresh_token: str


class CpuInfo(BaseModel):
    model: str
    cores: int
    usage_percent: float
    temp_celsius: float | None = None


class RamInfo(BaseModel):
    total_mb: int
    used_mb: int
    percent: float


class DiskInfo(BaseModel):
    mount: str
    total_gb: float
    used_gb: float
    percent: float


class NetworkInfo(BaseModel):
    bytes_sent: int
    bytes_recv: int


class SystemInfoResponse(BaseModel):
    hostname: str
    os: str
    uptime_seconds: int
    cpu: CpuInfo
    ram: RamInfo
    disks: list[DiskInfo]
    network: NetworkInfo


class PortMapping(BaseModel):
    host: int | None = None
    container: int
    protocol: str = "tcp"


class ContainerSummary(BaseModel):
    id: str
    name: str
    image: str
    status: str
    state_detail: str
    ports: list[PortMapping]
    created: str


class PaginatedContainers(BaseModel):
    items: list[ContainerSummary]
    total: int


class VolumeMount(BaseModel):
    source: str
    destination: str
    mode: str = "rw"


class ContainerDetail(BaseModel):
    id: str
    name: str
    image: str
    status: str
    state_detail: str
    created: str
    started_at: str | None = None
    finished_at: str | None = None
    exit_code: int | None = None
    ports: list[PortMapping]
    env: list[str]
    volumes: list[VolumeMount]
    networks: list[str]
    restart_policy: str
    labels: dict[str, str]


class ContainerStats(BaseModel):
    cpu_percent: float
    mem_mb: float
    net_in: int
    net_out: int


class ContainerLogs(BaseModel):
    logs: list[str]


class ActionResponse(BaseModel):
    detail: str


class ExecRequest(BaseModel):
    command: str
    timeout_sec: int = Field(default=30, ge=1, le=300)


class ExecResponse(BaseModel):
    stdout: str
    stderr: str
    exit_code: int


class ServiceSummary(BaseModel):
    name: str
    status: str
    enabled: bool


class PaginatedServices(BaseModel):
    items: list[ServiceSummary]
    total: int


class ServiceLogs(BaseModel):
    logs: list[str]


class AlertItem(BaseModel):
    id: str
    type: str
    message: str
    value: float | None = None
    threshold: float | None = None
    timestamp: str


class PaginatedAlerts(BaseModel):
    items: list[AlertItem]
    total: int
