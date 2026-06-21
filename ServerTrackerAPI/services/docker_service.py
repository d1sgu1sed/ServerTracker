from __future__ import annotations

import docker
from docker.errors import DockerException, NotFound

from models.schemas import (
    ContainerDetail,
    ContainerLogs,
    ContainerStats,
    ContainerSummary,
    PaginatedContainers,
    PortMapping,
    VolumeMount,
)

_client: docker.DockerClient | None = None


def _get_client() -> docker.DockerClient:
    global _client
    if _client is not None:
        try:
            _client.ping()
        except Exception:
            _client = None
    if _client is None:
        _client = docker.from_env()
    return _client


def _parse_ports(port_config: dict) -> list[PortMapping]:
    ports: list[PortMapping] = []
    if not port_config:
        return ports
    for container_port_proto, bindings in port_config.items():
        parts = container_port_proto.split("/")
        container_port = int(parts[0])
        protocol = parts[1] if len(parts) > 1 else "tcp"
        if bindings:
            for b in bindings:
                host_port = int(b["HostPort"]) if b.get("HostPort") else None
                ports.append(PortMapping(host=host_port, container=container_port, protocol=protocol))
        else:
            ports.append(PortMapping(host=None, container=container_port, protocol=protocol))
    return ports


def _container_to_summary(c) -> ContainerSummary:
    return ContainerSummary(
        id=c.short_id,
        name=c.name,
        image=",".join(c.image.tags) if c.image and c.image.tags else str(c.image),
        status=c.status,
        state_detail=c.attrs.get("Status", c.status),
        ports=_parse_ports(c.ports),
        created=c.attrs.get("Created", ""),
    )


def list_containers(
    status_filter: str | None = None,
    search: str | None = None,
    limit: int = 50,
    offset: int = 0,
) -> PaginatedContainers:
    client = _get_client()
    filters = {}
    if status_filter:
        filters["status"] = status_filter

    containers = client.containers.list(all=True, filters=filters)

    if search:
        search_lower = search.lower()
        containers = [
            c
            for c in containers
            if search_lower in c.name.lower()
            or (c.image and c.image.tags and any(search_lower in t.lower() for t in c.image.tags))
        ]

    total = len(containers)
    items = [_container_to_summary(c) for c in containers[offset : offset + limit]]
    return PaginatedContainers(items=items, total=total)


def get_container(container_id: str) -> ContainerDetail:
    client = _get_client()
    c = client.containers.get(container_id)
    attrs = c.attrs
    state = attrs.get("State", {})
    config = attrs.get("Config", {})
    host_config = attrs.get("HostConfig", {})
    network_settings = attrs.get("NetworkSettings", {})

    mounts = []
    for m in attrs.get("Mounts", []):
        mounts.append(
            VolumeMount(
                source=m.get("Source", ""),
                destination=m.get("Destination", ""),
                mode=m.get("Mode", "rw"),
            )
        )

    restart = host_config.get("RestartPolicy", {})
    restart_str = restart.get("Name", "no")
    if restart.get("MaximumRetryCount", 0) > 0:
        restart_str += f":{restart['MaximumRetryCount']}"

    networks = list(network_settings.get("Networks", {}).keys())

    return ContainerDetail(
        id=c.short_id,
        name=c.name,
        image=",".join(c.image.tags) if c.image and c.image.tags else str(c.image),
        status=c.status,
        state_detail=state.get("Status", c.status),
        created=attrs.get("Created", ""),
        started_at=state.get("StartedAt"),
        finished_at=state.get("FinishedAt"),
        exit_code=state.get("ExitCode"),
        ports=_parse_ports(c.ports),
        env=config.get("Env", []),
        volumes=mounts,
        networks=networks,
        restart_policy=restart_str,
        labels=config.get("Labels", {}),
    )


def start_container(container_id: str) -> None:
    client = _get_client()
    c = client.containers.get(container_id)
    c.start()


def stop_container(container_id: str) -> None:
    client = _get_client()
    c = client.containers.get(container_id)
    c.stop()


def restart_container(container_id: str) -> None:
    client = _get_client()
    c = client.containers.get(container_id)
    c.restart()


def get_container_logs(container_id: str, lines: int = 100, since: str | None = None) -> ContainerLogs:
    client = _get_client()
    c = client.containers.get(container_id)

    kwargs = {"tail": lines, "timestamps": True}
    if since:
        kwargs["since"] = since

    logs = c.logs(**kwargs).decode("utf-8", errors="replace")
    return ContainerLogs(logs=logs.splitlines())


def get_container_stats(container_id: str) -> ContainerStats:
    client = _get_client()
    c = client.containers.get(container_id)
    stats = c.stats(stream=False)

    cpu_delta = stats["cpu_stats"]["cpu_usage"]["total_usage"] - stats["precpu_stats"]["cpu_usage"]["total_usage"]
    system_delta = stats["cpu_stats"].get("system_cpu_usage", 0) - stats["precpu_stats"].get("system_cpu_usage", 0)
    num_cpus = stats["cpu_stats"].get("online_cpus", 1)
    cpu_percent = (cpu_delta / system_delta * num_cpus * 100.0) if system_delta > 0 else 0.0

    mem_usage = stats.get("memory_stats", {}).get("usage", 0)
    mem_mb = mem_usage / (1024**2)

    networks = stats.get("networks", {})
    net_in = sum(v.get("rx_bytes", 0) for v in networks.values())
    net_out = sum(v.get("tx_bytes", 0) for v in networks.values())

    return ContainerStats(
        cpu_percent=round(cpu_percent, 2),
        mem_mb=round(mem_mb, 2),
        net_in=net_in,
        net_out=net_out,
    )
