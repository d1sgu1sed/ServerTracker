package com.servertracker.data.repository

import com.servertracker.data.local.dao.ServerDao
import com.servertracker.data.local.entities.ServerEntity
import com.servertracker.data.remote.AgentApi
import com.servertracker.data.remote.ApiFactory
import com.servertracker.data.remote.dto.ContainerDetailDto
import com.servertracker.data.remote.dto.ContainerLogsDto
import com.servertracker.data.remote.dto.ContainerStatsDto
import com.servertracker.data.remote.dto.LoginRequest
import com.servertracker.data.remote.dto.PaginatedContainersDto
import com.servertracker.data.remote.dto.SystemInfoDto
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerRepository @Inject constructor(
    private val serverDao: ServerDao
) {
    fun observeServers(): Flow<List<ServerEntity>> = serverDao.observeAll()

    suspend fun getServer(id: String): ServerEntity? = serverDao.getById(id)

    suspend fun addServer(
        name: String,
        host: String,
        port: Int,
        password: String
    ): Result<ServerEntity> = runCatching {
        val baseUrl = "http://$host:$port/"
        val api = ApiFactory.create(baseUrl)
        val tokens = api.login(LoginRequest(password))

        val server = ServerEntity(
            id = UUID.randomUUID().toString(),
            name = name,
            host = host,
            port = port,
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken
        )
        serverDao.insert(server)
        server
    }

    suspend fun deleteServer(server: ServerEntity) = serverDao.delete(server)

    suspend fun getSystemInfo(server: ServerEntity): Result<SystemInfoDto> = runCatching {
        val api = createApi(server)
        api.getSystemInfo("Bearer ${server.accessToken}")
    }

    fun createApi(server: ServerEntity): AgentApi {
        val scheme = if (server.useTls) "https" else "http"
        return ApiFactory.create("$scheme://${server.host}:${server.port}/")
    }

    suspend fun updateTokens(serverId: String, accessToken: String, refreshToken: String) {
        val server = serverDao.getById(serverId) ?: return
        serverDao.update(server.copy(accessToken = accessToken, refreshToken = refreshToken))
    }

    suspend fun getContainers(
        serverId: String,
        status: String? = null,
        search: String? = null
    ): Result<PaginatedContainersDto> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.getContainers("Bearer ${server.accessToken}", status = status, search = search)
    }

    suspend fun getContainerDetail(serverId: String, containerId: String): Result<ContainerDetailDto> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.getContainerDetail("Bearer ${server.accessToken}", containerId)
    }

    suspend fun getContainerLogs(serverId: String, containerId: String, lines: Int = 200): Result<ContainerLogsDto> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.getContainerLogs("Bearer ${server.accessToken}", containerId, lines)
    }

    suspend fun getContainerStats(serverId: String, containerId: String): Result<ContainerStatsDto> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.getContainerStats("Bearer ${server.accessToken}", containerId)
    }

    suspend fun startContainer(serverId: String, containerId: String): Result<String> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.startContainer("Bearer ${server.accessToken}", containerId).detail
    }

    suspend fun stopContainer(serverId: String, containerId: String): Result<String> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.stopContainer("Bearer ${server.accessToken}", containerId).detail
    }

    suspend fun restartContainer(serverId: String, containerId: String): Result<String> = runCatching {
        val server = serverDao.getById(serverId) ?: throw IllegalStateException("Server not found")
        val api = createApi(server)
        api.restartContainer("Bearer ${server.accessToken}", containerId).detail
    }
}
