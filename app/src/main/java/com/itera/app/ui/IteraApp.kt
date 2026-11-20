package com.itera.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.itera.app.ui.navigation.IteraBottomBar
import com.itera.app.ui.navigation.IteraNavHost
import com.itera.app.ui.navigation.SUBJECT_DETAIL_ROUTE
import com.itera.app.ui.navigation.TopLevelDestination

@Composable
fun IteraApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // A subject's detail belongs to the Subjects tab.
    val selectedRoute = if (currentRoute == SUBJECT_DETAIL_ROUTE) {
        TopLevelDestination.Subjects.route
    } else {
        currentRoute
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            IteraBottomBar(
                currentRoute = selectedRoute,
                onNavigate = { destination ->
                    if (selectedRoute == destination.route && currentRoute != destination.route) {
                        // Tapping the tab we are already in goes back to its list.
                        navController.popBackStack(destination.route, inclusive = false)
                    } else {
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        },
    ) { padding ->
        IteraNavHost(
            navController = navController,
            modifier = Modifier.padding(padding),
        )
    }
}