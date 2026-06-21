package com.servertracker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PaginatedContainersDto(
    val items: List<ContainerSummaryDto>,
    val total: Int
)

@Serializable
data class ContainerSummaryDto(
    val id: String,
    val name: String,
    val image: String,
    val status: String,
    @SerialName("state_detail") val stateDetail: String,
    val ports: List<PortMappingDto>,
    val created: String
)

@Serializable
data class PortMappingDto(
    val host: Int? = null,
    val container: Int,
    val protocol: String = "tcp"
)

@Serializable
data class ContainerDetailDto(
    val id: String,
    val name: String,
    val image: String,
    val status: String,
    @SerialName("state_detail") val stateDetail: String,
    val created: String,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    @SerialName("exit_code") val exitCode: Int? = null,
    val ports: List<PortMappingDto> = emptyList(),
    val env: List<String> = emptyList(),
    val volumes: List<VolumeMountDto> = emptyList(),
    val networks: List<String> = emptyList(),
    @SerialName("restart_policy") val restartPolicy: String = "",
    val labels: Map<String, String> = emptyMap()
)

@Serializable
data class VolumeMountDto(
    val source: String,
    val destination: String,
    val mode: String = "rw"
)

@Serializable
data class ContainerLogsDto(
    val logs: List<String>
)

@Serializable
data class ContainerStatsDto(
    @SerialName("cpu_percent") val cpuPercent: Double,
    @SerialName("mem_mb") val memMb: Double,
    @SerialName("net_in") val netIn: Long,
    @SerialName("net_out") val netOut: Long
)

@Serializable
data class ActionResponseDto(val detail: String)
