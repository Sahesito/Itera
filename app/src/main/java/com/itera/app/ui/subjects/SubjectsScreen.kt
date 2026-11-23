package com.itera.app.ui.subjects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.data.repository.MAX_SUBJECT_NAME_LENGTH
import com.itera.app.data.repository.SubjectError
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.attendanceHealth
import com.itera.app.domain.model.Subject
import com.itera.app.ui.components.EmptyState
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraTag
import com.itera.app.ui.components.IteraTextField
import com.itera.app.ui.components.SkeletonCard
import com.itera.app.ui.components.SubjectColorPicker
import com.itera.app.ui.components.themedAccent
import com.itera.app.ui.components.themedContainer
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.subjectColorById

@Composable
fun SubjectsScreen(
    onOpenSubject: (String) -> Unit,
    viewModel: SubjectsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    SubjectsContent(
        state = state,
        onAdd = viewModel::onAddClick,
        onOpenSubject = onOpenSubject,
        onEditSubject = viewModel::onEditClick,
    )

    editor?.let { editorState ->
        SubjectEditorDialog(
            state = editorState,
            onNameChange = viewModel::onNameChange,
            onColorSelect = viewModel::onColorSelect,
            onSave = viewModel::onSave,
            onToggleArchive = viewModel::onToggleArchive,
            onDeleteRequest = viewModel::onDeleteRequest,
            onDismiss = viewModel::onDismiss,
        )
        if (editorState.confirmingDelete) {
            AlertDialog(
                onDismissRequest = viewModel::onDeleteCancel,
                title = { Text("Delete subject?") },
                text = {
                    Text(
                        "Its attendance and grades will be deleted. Its activities will not be " +
                                "deleted; they will stay in your list without a subject.",
                    )
                },
                confirmButton = {
                    IteraButton(
                        text = "Delete",
                        onClick = viewModel::onDeleteConfirm,
                        variant = IteraButtonVariant.Destructive,
                    )
                },
                dismissButton = {
                    IteraButton(
                        text = "Cancel",
                        onClick = viewModel::onDeleteCancel,
                        variant = IteraButtonVariant.Tertiary,
                    )
                },
            )
        }
    }
}

@Composable
private fun SubjectsContent(
    state: SubjectsUiState,
    onAdd: () -> Unit,
    onOpenSubject: (String) -> Unit,
    onEditSubject: (Subject) -> Unit,
) {
    val spacing = IteraTheme.spacing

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
                        text = "Subjects",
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
                state.isLoading -> {
                    items(3) { SkeletonCard() }
                }

                state.active.isEmpty() && state.archived.isEmpty() -> {
                    item(key = "empty") {
                        EmptyState(
                            title = "No subjects yet",
                            message = "Add your courses to organize assignments, exams and projects.",
                            icon = Icons.AutoMirrored.Filled.List,
                            actionLabel = "Add subject",
                            onAction = onAdd,
                        )
                    }
                }

                else -> {
                    items(state.active, key = { it.id }) { subject ->
                        SubjectCard(
                            subject = subject,
                            attendance = state.attendance[subject.id],
                            grades = state.grades[subject.id],
                            onOpen = { onOpenSubject(subject.id) },
                            onEdit = { onEditSubject(subject) },
                        )
                    }
                    if (state.archived.isNotEmpty()) {
                        item(key = "archivedHeader") {
                            Text(
                                text = "Archived",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = spacing.lg),
                            )
                        }
                        items(state.archived, key = { it.id }) { subject ->
                            SubjectCard(
                                subject = subject,
                                attendance = state.attendance[subject.id],
                                grades = state.grades[subject.id],
                                onOpen = { onOpenSubject(subject.id) },
                                onEdit = { onEditSubject(subject) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: Subject,
    attendance: AttendanceSummary?,
    grades: GradeSummary?,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
) {
    val color = subjectColorById(subject.colorId)
    val percent = attendance?.percent
    val health = attendance?.let { attendanceHealth(it, subject.minAttendancePercent) }

    IteraCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (subject.isArchived) 0.7f else 1f),
        onClick = onOpen,
        containerColor = color.themedContainer(),
        accentColor = color.themedAccent(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (percent != null && health != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${percentText(percent)} attendance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IteraTag(text = health.label(), colors = health.colors(IteraTheme.colors))
                    }
                } else {
                    Text(
                        text = "No attendance yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                grades?.average?.let { average ->
                    Text(
                        text = "Average ${formatNumber(average)} / ${formatNumber(subject.gradeMax)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (subject.isArchived) {
                    IteraTag(text = "Archived", colors = IteraTheme.colors.noDeadline)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit ${subject.name}",
                )
            }
        }
    }
}

@Composable
private fun SubjectEditorDialog(
    state: SubjectEditorState,
    onNameChange: (String) -> Unit,
    onColorSelect: (String) -> Unit,
    onSave: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteRequest: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = IteraTheme.spacing

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = IteraShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Text(
                    text = if (state.id == null) "New subject" else "Edit subject",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                IteraTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = "Name",
                    errorMessage = state.error?.message(),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                )

                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SubjectColorPicker(selectedId = state.colorId, onSelect = onColorSelect)

                IteraButton(
                    text = "Save",
                    onClick = onSave,
                    loading = state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                IteraButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = IteraButtonVariant.Tertiary,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.id != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        IteraButton(
                            text = if (state.isArchived) "Restore" else "Archive",
                            onClick = onToggleArchive,
                            variant = IteraButtonVariant.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        IteraButton(
                            text = "Delete",
                            onClick = onDeleteRequest,
                            variant = IteraButtonVariant.Destructive,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun SubjectError.message(): String = when (this) {
    SubjectError.BLANK_NAME -> "Enter a name"
    SubjectError.NAME_TOO_LONG -> "Use at most $MAX_SUBJECT_NAME_LENGTH characters"
    SubjectError.DUPLICATE_NAME -> "A subject with this name already exists"
}