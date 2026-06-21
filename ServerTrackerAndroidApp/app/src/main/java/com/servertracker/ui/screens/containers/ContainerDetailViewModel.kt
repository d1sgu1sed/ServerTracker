package com.servertracker.ui.screens.containers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.servertracker.data.remote.dto.ContainerDetailDto
import com.servertracker.data.remote.dto.ContainerStatsDto
import com.servertracker.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContainerDetailUiState(
    val detail: ContainerDetailDto? = null,
    val stats: ContainerStatsDto? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val actionMessage: String? = null
)

@HiltViewModel
class ContainerDetailViewModel @Inject constructor(
    private val repository: ServerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContainerDetailUiState())
    val uiState: StateFlow<ContainerDetailUiState> = _uiState.asStateFlow()

    private var serverId: String = ""
    private var containerId: String = ""
    private var statsJob: Job? = null

    fun init(serverId: String, containerId: String) {
        this.serverId = serverId
        this.containerId = containerId
        loadDetail()
        startStatsPolling()
    }

    private fun loadDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getContainerDetail(serverId, containerId)
                .onSuccess { detail -> _uiState.update { it.copy(detail = detail, isLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
        }
    }

    private fun startStatsPolling() {
        statsJob?.cancel()
        statsJob = viewModelScope.launch {
            while (true) {
                repository.getContainerStats(serverId, containerId)
                    .onSuccess { stats -> _uiState.update { it.copy(stats = stats) } }
                delay(5000)
            }
        }
    }

    fun startContainer() {
        containerAction { repository.startContainer(serverId, containerId) }
    }

    fun stopContainer() {
        containerAction { repository.stopContainer(serverId, containerId) }
    }

    fun restartContainer() {
        containerAction { repository.restartContainer(serverId, containerId) }
    }

    fun clearActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    private fun containerAction(action: suspend () -> Result<String>) {
        viewModelScope.launch {
            action()
                .onSuccess { msg ->
                    _uiState.update { it.copy(actionMessage = msg) }
                    loadDetail()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(actionMessage = "Error: ${e.message}") }
                }
        }
    }

    override fun onCleared() {
        statsJob?.cancel()
        super.onCleared()
    }
}
