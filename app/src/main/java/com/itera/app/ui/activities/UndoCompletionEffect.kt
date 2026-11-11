package com.itera.app.ui.activities

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Shows "Marked as done" with an Undo action whenever an activity is completed. */
@Composable
fun UndoCompletionEffect(
    viewModel: ActivitiesViewModel,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ActivityEvent.Completed -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "Marked as done",
                        actionLabel = "Undo",
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onUndoComplete(event.id)
                    }
                }
            }
        }
    }
}