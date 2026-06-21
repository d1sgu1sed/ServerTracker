package com.servertracker.ui.screens.containers

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.servertracker.R
import com.servertracker.data.remote.dto.ContainerDetailDto
import com.servertracker.data.remote.dto.ContainerStatsDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContainerDetailScreen(
    serverId: String,
    containerId: String,
    onNavigateBack: () -> Unit,
    onViewLogs: () -> Unit,
    viewModel: ContainerDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(serverId, containerId) { viewModel.init(serverId, containerId) }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.detail?.name ?: stringResource(R.string.container_detail)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val detail = state.detail
        if (detail == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.error != null) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                } else {
                    CircularProgressIndicator()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                StatusAndActions(detail, viewModel)
                StatsCard(state.stats)
                InfoCard(detail)
                PortsCard(detail)
                if (detail.volumes.isNotEmpty()) VolumesCard(detail)
                LogsButton(onViewLogs)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatusAndActions(detail: ContainerDetailDto, viewModel: ContainerDetailViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Circle,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = statusColor(detail.status)
                )
                Spacer(Modifier.width(8.dp))
                Text(detail.stateDetail, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isRunning = detail.status == "running"
                if (isRunning) {
                    Button(
                        onClick = { viewModel.stopContainer() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.stop))
                    }
                    FilledTonalButton(
                        onClick = { viewModel.restartContainer() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.restart))
                    }
                } else {
                    Button(
                        onClick = { viewModel.startContainer() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.start))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsCard(stats: ContainerStatsDto?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.live_stats), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (stats == null) {
                Text(stringResource(R.string.loading_stats), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU", style = MaterialTheme.typography.bodySmall)
                    Text("%.1f%%".format(stats.cpuPercent), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                }
                LinearProgressIndicator(
                    progress = { (stats.cpuPercent / 100).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.ram), style = MaterialTheme.typography.bodySmall)
                    Text("%.1f MB".format(stats.memMb), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net In: ${formatBytes(stats.netIn)}", style = MaterialTheme.typography.bodySmall)
                    Text("Net Out: ${formatBytes(stats.netOut)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(detail: ContainerDetailDto) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.info), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            InfoRow(stringResource(R.string.image), detail.image)
            InfoRow("ID", detail.id.take(12))
            InfoRow(stringResource(R.string.created), detail.created)
            detail.startedAt?.let { InfoRow(stringResource(R.string.started_at), it) }
            if (detail.restartPolicy.isNotBlank()) InfoRow(stringResource(R.string.restart_policy), detail.restartPolicy)
            if (detail.networks.isNotEmpty()) InfoRow(stringResource(R.string.networks), detail.networks.joinToString(", "))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
private fun PortsCard(detail: ContainerDetailDto) {
    if (detail.ports.isEmpty()) return
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.ports), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            detail.ports.forEach { port ->
                val hostStr = port.host?.toString() ?: "-"
                Text(
                    "$hostStr → ${port.container}/${port.protocol}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun VolumesCard(detail: ContainerDetailDto) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.volumes), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            detail.volumes.forEach { vol ->
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Text(
                        "${vol.source} → ${vol.destination} (${vol.mode})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun LogsButton(onViewLogs: () -> Unit) {
    OutlinedButton(
        onClick = onViewLogs,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.view_logs))
    }
}

private fun statusColor(status: String): Color = when (status) {
    "running" -> Color(0xFF4CAF50)
    "exited" -> Color(0xFFF44336)
    "paused" -> Color(0xFFFF9800)
    "restarting" -> Color(0xFF2196F3)
    else -> Color.Gray
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    val gb = mb / 1024.0
    return "%.2f GB".format(gb)
}
