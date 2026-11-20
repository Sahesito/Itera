package com.itera.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.itera.app.ui.calendar.CalendarScreen
import com.itera.app.ui.settings.SettingsScreen
import com.itera.app.ui.subjects.SubjectsScreen
import com.itera.app.ui.subjects.detail.SubjectDetailScreen
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.LocalReducedMotion
import com.itera.app.ui.today.TodayScreen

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
        composable(TopLevelDestination.Today.route) { TodayScreen() }
        composable(TopLevelDestination.Calendar.route) { CalendarScreen() }
        composable(TopLevelDestination.Subjects.route) {
            SubjectsScreen(
                onOpenSubject = { subjectId ->
                    navController.navigate(subjectDetailRoute(subjectId))
                },
            )
        }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
        composable(
            route = SUBJECT_DETAIL_ROUTE,
            arguments = listOf(navArgument(SUBJECT_ID_ARG) { type = NavType.StringType }),
        ) {
            SubjectDetailScreen(onBack = { navController.popBackStack() })
        }
    }
}