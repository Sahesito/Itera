package com.itera.app.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.domain.model.Priority
import com.itera.app.ui.activities.ActivitiesUiState
import com.itera.app.ui.activities.ActivitiesViewModel
import com.itera.app.ui.activities.ActivityEditorSheet
import com.itera.app.ui.activities.ActivityEvent
import com.itera.app.ui.activities.ActivityRow
import com.itera.app.ui.activities.formatDeadline
import com.itera.app.ui.activities.label
import com.itera.app.ui.components.EmptyState
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraCheckCircle
import com.itera.app.ui.components.IteraLinearProgress
import com.itera.app.ui.components.IteraTag
import com.itera.app.ui.components.SkeletonCard
import com.itera.app.ui.components.themedAccent
import com.itera.app.ui.components.themedContainer
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.subjectColorById
import java.time.ZoneId

@Composable
fun TodayScreen(viewModel: ActivitiesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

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

    Box(modifier = Modifier.fillMaxSize()) {
        ActivitiesContent(
            state = state,
            onAdd = viewModel::onNewClick,
            onActivityClick = viewModel::onEditClick,
            onToggleCompleted = viewModel::onToggleCompleted,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    editor?.let { editorState ->
        val selectable = state.activeSubjects +
                state.archivedSubjects.filter { it.id == editorState.subjectId }
        ActivityEditorSheet(
            state = editorState,
            subjects = selectable,
            viewModel = viewModel,
        )
    }
}

@Composable
private fun ActivitiesContent(
    state: ActivitiesUiState,
    onAdd: () -> Unit,
    onActivityClick: (String) -> Unit,
    onToggleCompleted: (ActivityRow, Boolean) -> Unit,
) {
    val spacing = IteraTheme.spacing
    val deviceZone = remember { ZoneId.systemDefault() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = spacing.maxContentWidth)
                .fillMaxWidth(),
            contentPadding = PaddingValues(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Activities",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IteraButton(
                        text = "Add",
                        onClick = onAdd,
                        icon = Icons.Default.Add,
                    )
                }
            }

            when {
                state.isLoading -> items(3) { SkeletonCard() }

                state.rows.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        title = "No activities yet",
                        message = "Add an assignment, exam or project with its exact deadline.",
                        icon = Icons.Default.DateRange,
                        actionLabel = "Add activity",
                        onAction = onAdd,
                    )
                }

                else -> items(state.rows, key = { it.activity.id }) { row ->
                    ActivityCard(
                        row = row,
                        deviceZone = deviceZone,
                        onClick = { onActivityClick(row.activity.id) },
                        onToggleCompleted = { onToggleCompleted(row, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityCard(
    row: ActivityRow,
    deviceZone: ZoneId,
    onClick: () -> Unit,
    onToggleCompleted: (Boolean) -> Unit,
) {
    val summary = row.activity
    val subjectColor = row.subject?.let { subjectColorById(it.colorId) }
    val deadlineText = formatDeadline(summary.deadline, deviceZone)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    IteraCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (summary.isCompleted) 0.6f else 1f),
        onClick = onClick,
        containerColor = subjectColor?.themedContainer() ?: MaterialTheme.colorScheme.surface,
        accentColor = subjectColor?.themedAccent(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(
                        row.subject?.name,
                        summary.type.label(summary.customTypeLabel),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = onSurface,
                    textDecoration = if (summary.isCompleted) TextDecoration.LineThrough else null,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = deadlineText.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurface,
                )
                deadlineText.referenceNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant,
                    )
                }
            }
            IteraCheckCircle(
                checked = summary.isCompleted,
                onCheckedChange = onToggleCompleted,
                contentDescription = "Mark ${summary.title} as done",
            )
        }

        if (summary.subtasksTotal > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${summary.subtasksDone}/${summary.subtasksTotal} subtasks",
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            IteraLinearProgress(
                progress = summary.subtasksDone.toFloat() / summary.subtasksTotal,
                barHeight = 6.dp,
            )
        }
        if (summary.priority == Priority.HIGH) {
            Row(modifier = Modifier.padding(top = 8.dp)) {
                IteraTag(text = "High priority", colors = IteraTheme.colors.priorityHigh)
            }
        }
    }
}