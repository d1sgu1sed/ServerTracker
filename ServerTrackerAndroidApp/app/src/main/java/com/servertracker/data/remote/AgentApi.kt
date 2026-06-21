package com.servertracker.data.remote

import com.servertracker.data.remote.dto.AccessTokenResponse
import com.servertracker.data.remote.dto.ActionResponseDto
import com.servertracker.data.remote.dto.ContainerDetailDto
import com.servertracker.data.remote.dto.ContainerLogsDto
import com.servertracker.data.remote.dto.ContainerStatsDto
import com.servertracker.data.remote.dto.LoginRequest
import com.servertracker.data.remote.dto.PaginatedContainersDto
import com.servertracker.data.remote.dto.RefreshRequest
import com.servertracker.data.remote.dto.SystemInfoDto
import com.servertracker.data.remote.dto.TokenResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AgentApi {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AccessTokenResponse

    @GET("system/info")
    suspend fun getSystemInfo(@Header("Authorization") auth: String): SystemInfoDto

    @GET("docker/containers")
    suspend fun getContainers(
        @Header("Authorization") auth: String,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): PaginatedContainersDto

    @POST("docker/containers/{id}/start")
    suspend fun startContainer(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String
    ): ActionResponseDto

    @POST("docker/containers/{id}/stop")
    suspend fun stopContainer(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String
    ): ActionResponseDto

    @POST("docker/containers/{id}/restart")
    suspend fun restartContainer(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String
    ): ActionResponseDto

    @GET("docker/containers/{id}")
    suspend fun getContainerDetail(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String
    ): ContainerDetailDto

    @GET("docker/containers/{id}/logs")
    suspend fun getContainerLogs(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String,
        @Query("lines") lines: Int = 200
    ): ContainerLogsDto

    @GET("docker/containers/{id}/stats")
    suspend fun getContainerStats(
        @Header("Authorization") auth: String,
        @Path("id") containerId: String
    ): ContainerStatsDto
}
