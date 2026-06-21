package com.servertracker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SystemInfoDto(
    val hostname: String,
    val os: String,
    @SerialName("uptime_seconds") val uptimeSeconds: Int,
    val cpu: CpuInfoDto,
    val ram: RamInfoDto,
    val disks: List<DiskInfoDto>,
    val network: NetworkInfoDto
)

@Serializable
data class CpuInfoDto(
    val model: String,
    val cores: Int,
    @SerialName("usage_percent") val usagePercent: Double,
    @SerialName("temp_celsius") val tempCelsius: Double? = null
)

@Serializable
data class RamInfoDto(
    @SerialName("total_mb") val totalMb: Int,
    @SerialName("used_mb") val usedMb: Int,
    val percent: Double
)

@Serializable
data class DiskInfoDto(
    val mount: String,
    @SerialName("total_gb") val totalGb: Double,
    @SerialName("used_gb") val usedGb: Double,
    val percent: Double
)

@Serializable
data class NetworkInfoDto(
    @SerialName("bytes_sent") val bytesSent: Long,
    @SerialName("bytes_recv") val bytesRecv: Long
)
