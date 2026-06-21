from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path

import yaml


@dataclass
class TlsConfig:
    cert: str = ""
    key: str = ""
    fingerprint: str = ""


@dataclass
class NotificationsConfig:
    enabled: bool = True
    cpu_threshold: int = 85
    ram_threshold: int = 90
    disk_threshold: int = 80


@dataclass
class MetricsConfig:
    ws_interval_sec: int = 5


@dataclass
class ExecConfig:
    whitelist_commands: list[str] = field(default_factory=list)


@dataclass
class AppConfig:
    server_name: str = "server"
    agent_port: int = 8765
    secret_key: str = "CHANGE_ME"
    allowed_ips: list[str] = field(default_factory=list)
    log_level: str = "info"
    tls: TlsConfig = field(default_factory=TlsConfig)
    notifications: NotificationsConfig = field(default_factory=NotificationsConfig)
    metrics: MetricsConfig = field(default_factory=MetricsConfig)
    exec: ExecConfig = field(default_factory=ExecConfig)


def load_config(path: str = "config.yaml") -> AppConfig:
    config_path = Path(path)
    if not config_path.exists():
        return AppConfig()

    with open(config_path) as f:
        raw = yaml.safe_load(f) or {}

    tls_raw = raw.get("tls", {})
    tls = TlsConfig(
        cert=tls_raw.get("cert", ""),
        key=tls_raw.get("key", ""),
        fingerprint=tls_raw.get("fingerprint", ""),
    )

    notif_raw = raw.get("notifications", {})
    notifications = NotificationsConfig(
        enabled=notif_raw.get("enabled", True),
        cpu_threshold=notif_raw.get("cpu_threshold", 85),
        ram_threshold=notif_raw.get("ram_threshold", 90),
        disk_threshold=notif_raw.get("disk_threshold", 80),
    )

    metrics_raw = raw.get("metrics", {})
    metrics = MetricsConfig(
        ws_interval_sec=metrics_raw.get("ws_interval_sec", 5),
    )

    exec_raw = raw.get("exec", {})
    exec_cfg = ExecConfig(
        whitelist_commands=exec_raw.get("whitelist_commands", []),
    )

    return AppConfig(
        server_name=raw.get("server_name", "server"),
        agent_port=raw.get("agent_port", 8765),
        secret_key=raw.get("secret_key", "CHANGE_ME"),
        allowed_ips=raw.get("allowed_ips", []),
        log_level=raw.get("log_level", "info"),
        tls=tls,
        notifications=notifications,
        metrics=metrics,
        exec=exec_cfg,
    )
