package com.servertracker.ui.screens.serverlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.servertracker.data.local.entities.ServerEntity
import com.servertracker.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerListUiState(
    val servers: List<ServerEntity> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ServerListViewModel @Inject constructor(
    private val repository: ServerRepository
) : ViewModel() {

    val uiState: StateFlow<ServerListUiState> = repository.observeServers()
        .map { servers -> ServerListUiState(servers = servers, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ServerListUiState())

    fun deleteServer(server: ServerEntity) {
        viewModelScope.launch { repository.deleteServer(server) }
    }
}
