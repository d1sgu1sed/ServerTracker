from __future__ import annotations

import platform
import time

import psutil

from models.schemas import CpuInfo, DiskInfo, NetworkInfo, RamInfo, SystemInfoResponse


def get_cpu_model() -> str:
    try:
        with open("/proc/cpuinfo") as f:
            for line in f:
                if line.startswith("model name"):
                    return line.split(":")[1].strip()
    except (FileNotFoundError, IndexError):
        pass
    return platform.processor() or "Unknown"


def get_cpu_temp() -> float | None:
    temps = psutil.sensors_temperatures()
    if not temps:
        return None
    for name in ("coretemp", "cpu_thermal", "k10temp", "cpu-thermal"):
        if name in temps and temps[name]:
            return temps[name][0].current
    first = next(iter(temps.values()), [])
    if first:
        return first[0].current
    return None


def collect_system_info() -> SystemInfoResponse:
    cpu_percent = psutil.cpu_percent(interval=0.5)
    cpu_count = psutil.cpu_count(logical=True) or 1
    mem = psutil.virtual_memory()
    net = psutil.net_io_counters()
    boot_time = psutil.boot_time()

    disks: list[DiskInfo] = []
    seen_devices: set[str] = set()
    for part in psutil.disk_partitions(all=False):
        if part.device in seen_devices:
            continue
        seen_devices.add(part.device)
        try:
            usage = psutil.disk_usage(part.mountpoint)
            disks.append(
                DiskInfo(
                    mount=part.mountpoint,
                    total_gb=round(usage.total / (1024**3), 2),
                    used_gb=round(usage.used / (1024**3), 2),
                    percent=usage.percent,
                )
            )
        except PermissionError:
            continue

    return SystemInfoResponse(
        hostname=platform.node(),
        os=f"{platform.system()} {platform.release()}",
        uptime_seconds=int(time.time() - boot_time),
        cpu=CpuInfo(
            model=get_cpu_model(),
            cores=cpu_count,
            usage_percent=cpu_percent,
            temp_celsius=get_cpu_temp(),
        ),
        ram=RamInfo(
            total_mb=int(mem.total / (1024**2)),
            used_mb=int(mem.used / (1024**2)),
            percent=mem.percent,
        ),
        disks=disks,
        network=NetworkInfo(
            bytes_sent=net.bytes_sent,
            bytes_recv=net.bytes_recv,
        ),
    )
