package com.servertracker.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.servertracker.data.remote.WebSocketManager
import com.servertracker.data.remote.dto.SystemInfoDto
import com.servertracker.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

enum class ConnectionStatus { CONNECTED, DISCONNECTED, RECONNECTING }

data class DashboardUiState(
    val serverName: String = "",
    val systemInfo: SystemInfoDto? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: ServerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }
    private var wsJob: Job? = null
    private var serverId: String? = null
    private var retryCount = 0

    fun connect(serverId: String) {
        this.serverId = serverId
        viewModelScope.launch {
            val server = repository.getServer(serverId) ?: return@launch
            _uiState.update { it.copy(serverName = server.name) }

            repository.getSystemInfo(server)
                .onSuccess { info -> _uiState.update { it.copy(systemInfo = info, error = null) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }

            connectWebSocket(server.host, server.port, server.accessToken, server.useTls)
        }
    }

    private fun connectWebSocket(host: String, port: Int, token: String, useTls: Boolean) {
        wsJob?.cancel()
        _uiState.update { it.copy(connectionStatus = ConnectionStatus.RECONNECTING) }

        wsJob = viewModelScope.launch {
            WebSocketManager.connectMetrics(host, port, token, useTls)
                .catch { e ->
                    _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED) }
                    scheduleReconnect(host, port, token, useTls)
                }
                .collect { message ->
                    retryCount = 0
                    _uiState.update { it.copy(connectionStatus = ConnectionStatus.CONNECTED) }
                    parseMetrics(message)
                }

            _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED) }
            scheduleReconnect(host, port, token, useTls)
        }
    }

    private fun parseMetrics(message: String) {
        try {
            val wrapper = json.decodeFromString<MetricsWrapper>(message)
            _uiState.update { it.copy(systemInfo = wrapper.data, error = null) }
        } catch (_: Exception) { }
    }

    private fun scheduleReconnect(host: String, port: Int, token: String, useTls: Boolean) {
        viewModelScope.launch {
            val delayMs = when {
                retryCount < 3 -> (1L shl retryCount) * 1000
                else -> 30_000L
            }
            retryCount++
            delay(delayMs)
            connectWebSocket(host, port, token, useTls)
        }
    }

    override fun onCleared() {
        wsJob?.cancel()
        super.onCleared()
    }
}

@kotlinx.serialization.Serializable
private data class MetricsWrapper(
    val type: String,
    val timestamp: String = "",
    val data: SystemInfoDto
)
