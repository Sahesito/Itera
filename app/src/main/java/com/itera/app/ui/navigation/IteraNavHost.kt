package com.itera.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.itera.app.ui.components.EmptyState
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.LocalReducedMotion
import com.itera.app.ui.settings.SettingsScreen
import com.itera.app.ui.subjects.SubjectsScreen
import com.itera.app.ui.today.TodayScreen
import com.itera.app.ui.calendar.CalendarScreen

@Composable
fun IteraNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val duration = if (LocalReducedMotion.current) 0 else IteraMotion.Standard

    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Today.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(duration)) },
        exitTransition = { fadeOut(tween(duration)) },
        popEnterTransition = { fadeIn(tween(duration)) },
        popExitTransition = { fadeOut(tween(duration)) },
    ) {
        TopLevelDestination.entries.forEach { destination ->
            composable(destination.route) {
                when (destination) {
                    TopLevelDestination.Today -> TodayScreen()
                    TopLevelDestination.Calendar -> CalendarScreen()
                    TopLevelDestination.Subjects -> SubjectsScreen()
                    TopLevelDestination.Settings -> SettingsScreen()
                }
            }
        }
    }
}

/** Temporary screen until each tab gets its real content. */
@Composable
private fun TabPlaceholder(destination: TopLevelDestination) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            title = destination.label,
            message = "This screen is coming in a later step.",
            icon = destination.icon,
        )
    }
}