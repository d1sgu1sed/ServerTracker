package com.servertracker.ui.screens.containers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.servertracker.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContainerLogsUiState(
    val logs: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val containerName: String = ""
)

@HiltViewModel
class ContainerLogsViewModel @Inject constructor(
    private val repository: ServerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContainerLogsUiState())
    val uiState: StateFlow<ContainerLogsUiState> = _uiState.asStateFlow()

    private var serverId: String = ""
    private var containerId: String = ""

    fun init(serverId: String, containerId: String) {
        this.serverId = serverId
        this.containerId = containerId
        loadLogs()
        loadContainerName()
    }

    private fun loadContainerName() {
        viewModelScope.launch {
            repository.getContainerDetail(serverId, containerId)
                .onSuccess { detail -> _uiState.update { it.copy(containerName = detail.name) } }
        }
    }

    fun loadLogs(lines: Int = 200) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getContainerLogs(serverId, containerId, lines)
                .onSuccess { result ->
                    _uiState.update { it.copy(logs = result.logs, isLoading = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
        }
    }
}
