package com.nathargo.caloriefit.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.ui.activities.ActivitiesScreen
import com.nathargo.caloriefit.ui.body.BodyScreen
import com.nathargo.caloriefit.ui.home.HomeScreen
import com.nathargo.caloriefit.ui.sources.SourcesScreen

private object Route {
    const val HOME = "home"
    const val ACTIVITIES = "activities"
    const val BODY = "body"
    const val SOURCES = "sources"
}

private data class BottomDestination(val route: String, val label: String, val icon: ImageVector)

private val bottomDestinations = listOf(
    BottomDestination(Route.HOME, "Accueil", Icons.Filled.Home),
    BottomDestination(Route.ACTIVITIES, "Dépense", Icons.Filled.LocalFireDepartment),
    BottomDestination(Route.BODY, "Corporel", Icons.Filled.MonitorWeight),
    BottomDestination(Route.SOURCES, "Sources", Icons.Filled.Source),
)

@Composable
fun CalorieFitRoot(manager: HealthConnectManager) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val app = navController.context.applicationContext as CalorieFitApplication

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomDestinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Route.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Route.HOME) {
                HomeScreen(onOpenSources = { navController.navigate(Route.SOURCES) { launchSingleTop = true } })
            }
            composable(Route.ACTIVITIES) {
                ActivitiesScreen(app = app)
            }
            composable(Route.BODY) { BodyScreen() }
            composable(Route.SOURCES) { SourcesScreen(manager) }
        }
    }
}
