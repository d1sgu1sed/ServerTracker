package com.servertracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.servertracker.ui.screens.addserver.AddServerScreen
import com.servertracker.ui.screens.containers.ContainerDetailScreen
import com.servertracker.ui.screens.containers.ContainerLogsScreen
import com.servertracker.ui.screens.containers.ContainersScreen
import com.servertracker.ui.screens.dashboard.DashboardScreen
import com.servertracker.ui.screens.serverlist.ServerListScreen
import kotlinx.serialization.Serializable

@Serializable
object ServerListRoute

@Serializable
data class AddServerRoute(val serverId: String? = null)

@Serializable
data class DashboardRoute(val serverId: String)

@Serializable
data class ContainersRoute(val serverId: String)

@Serializable
data class ContainerDetailRoute(val serverId: String, val containerId: String)

@Serializable
data class ContainerLogsRoute(val serverId: String, val containerId: String)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ServerListRoute) {
        composable<ServerListRoute> {
            ServerListScreen(
                onAddServer = { navController.navigate(AddServerRoute()) },
                onServerClick = { serverId -> navController.navigate(DashboardRoute(serverId)) }
            )
        }
        composable<AddServerRoute> {
            AddServerScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<DashboardRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<DashboardRoute>()
            DashboardScreen(
                serverId = route.serverId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToContainers = { navController.navigate(ContainersRoute(route.serverId)) }
            )
        }
        composable<ContainersRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ContainersRoute>()
            ContainersScreen(
                serverId = route.serverId,
                onNavigateBack = { navController.popBackStack() },
                onContainerClick = { containerId ->
                    navController.navigate(ContainerDetailRoute(route.serverId, containerId))
                }
            )
        }
        composable<ContainerDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ContainerDetailRoute>()
            ContainerDetailScreen(
                serverId = route.serverId,
                containerId = route.containerId,
                onNavigateBack = { navController.popBackStack() },
                onViewLogs = {
                    navController.navigate(ContainerLogsRoute(route.serverId, route.containerId))
                }
            )
        }
        composable<ContainerLogsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ContainerLogsRoute>()
            ContainerLogsScreen(
                serverId = route.serverId,
                containerId = route.containerId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
