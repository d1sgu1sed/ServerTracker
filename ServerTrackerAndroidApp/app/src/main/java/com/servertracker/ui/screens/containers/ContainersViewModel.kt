package com.servertracker.ui.screens.containers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.servertracker.data.remote.dto.ContainerSummaryDto
import com.servertracker.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContainersUiState(
    val containers: List<ContainerSummaryDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val statusFilter: String? = null,
    val actionMessage: String? = null
)

@HiltViewModel
class ContainersViewModel @Inject constructor(
    private val repository: ServerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContainersUiState())
    val uiState: StateFlow<ContainersUiState> = _uiState.asStateFlow()

    private var serverId: String = ""

    fun init(serverId: String) {
        this.serverId = serverId
        loadContainers()
    }

    fun loadContainers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getContainers(
                serverId,
                status = _uiState.value.statusFilter,
                search = _uiState.value.searchQuery.ifBlank { null }
            )
                .onSuccess { result ->
                    _uiState.update { it.copy(containers = result.items, isLoading = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
        }
    }

    fun onSearchChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadContainers()
    }

    fun onStatusFilterChanged(status: String?) {
        _uiState.update { it.copy(statusFilter = status) }
        loadContainers()
    }

    fun startContainer(containerId: String) {
        containerAction(containerId) { repository.startContainer(serverId, containerId) }
    }

    fun stopContainer(containerId: String) {
        containerAction(containerId) { repository.stopContainer(serverId, containerId) }
    }

    fun restartContainer(containerId: String) {
        containerAction(containerId) { repository.restartContainer(serverId, containerId) }
    }

    fun clearActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    private fun containerAction(containerId: String, action: suspend () -> Result<String>) {
        viewModelScope.launch {
            action()
                .onSuccess { msg ->
                    _uiState.update { it.copy(actionMessage = msg) }
                    loadContainers()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(actionMessage = "Error: ${e.message}") }
                }
        }
    }
}
