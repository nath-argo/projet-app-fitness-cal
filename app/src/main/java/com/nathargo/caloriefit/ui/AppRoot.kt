package com.nathargo.caloriefit.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch

private object Route {
    const val HOME = "home"
    const val ACTIVITIES = "activities"
    const val BODY = "body"
    const val SOURCES = "sources"
}

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private data class DrawerDestination(val route: String?, val label: String, val icon: ImageVector)

private val bottomDestinations = listOf(
    Destination(Route.HOME, "Accueil", Icons.Filled.Home),
    Destination(Route.ACTIVITIES, "D\u00e9pense", Icons.Filled.LocalFireDepartment),
    Destination(Route.BODY, "Corporel", Icons.Filled.MonitorWeight),
)

private val drawerDestinations = listOf(
    DrawerDestination(Route.HOME, "Accueil", Icons.Filled.Home),
    DrawerDestination(Route.ACTIVITIES, "D\u00e9pense calorique", Icons.Filled.LocalFireDepartment),
    DrawerDestination(Route.BODY, "Corporel", Icons.Filled.MonitorWeight),
    DrawerDestination(Route.SOURCES, "Sources & diagnostic", Icons.Filled.Source),
    // Phase future : onglet Nutrition (entr\u00e9e de calories).
    DrawerDestination(null, "Nutrition \u2014 bient\u00f4t", Icons.Filled.Restaurant),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalorieFitRoot(manager: HealthConnectManager) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val app = navController.context.applicationContext as CalorieFitApplication
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val title = when (currentRoute) {
        Route.ACTIVITIES -> "D\u00e9pense calorique"
        Route.BODY -> "Corporel"
        Route.SOURCES -> "Sources & diagnostic"
        else -> "Calorie Fit Tracker"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                drawerDestinations.forEach { destination ->
                    NavigationDrawerItem(
                        label = { Text(destination.label) },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        selected = destination.route != null && currentRoute == destination.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            // route == null : entrée future (Nutrition), aucune navigation.
                            destination.route?.let { route ->
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menu")
                        }
                    },
                )
            },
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
                composable(Route.HOME) { HomeScreen() }
                composable(Route.ACTIVITIES) { ActivitiesScreen(app = app) }
                composable(Route.BODY) { BodyScreen() }
                composable(Route.SOURCES) { SourcesScreen(manager) }
            }
        }
    }
}
