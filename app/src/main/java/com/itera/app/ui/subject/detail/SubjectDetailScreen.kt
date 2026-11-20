package com.itera.app.ui.subjects.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.data.repository.AttendanceError
import com.itera.app.domain.academic.absencesLeft
import com.itera.app.domain.academic.attendanceHealth
import com.itera.app.domain.academic.AttendanceHealth
import com.itera.app.domain.model.AttendanceRecord
import com.itera.app.domain.model.AttendanceStatus
import com.itera.app.domain.model.Subject
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.ui.activities.formatDateFull
import com.itera.app.ui.components.EmptyState
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraDatePickerDialog
import com.itera.app.ui.components.IteraPickerField
import com.itera.app.ui.components.IteraProgressRing
import com.itera.app.ui.components.IteraSegmentedControl
import com.itera.app.ui.components.IteraTag
import com.itera.app.ui.components.IteraTextField
import com.itera.app.ui.components.SkeletonCard
import com.itera.app.ui.subjects.colors
import com.itera.app.ui.subjects.label
import com.itera.app.ui.subjects.percentText
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme

@Composable
fun SubjectDetailScreen(
    onBack: () -> Unit,
    viewModel: SubjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    DetailContent(
        state = state,
        onBack = onBack,
        onQuickMark = viewModel::onQuickMark,
        onClearToday = viewModel::onClearToday,
        onAddOtherDay = viewModel::onAddOtherDay,
        onEditRecord = viewModel::onEditRecord,
    )

    editor?.let { editorState ->
        AttendanceEditorDialog(
            state = editorState,
            onStatusChange = viewModel::onStatusChange,
            onNoteChange = viewModel::onNoteChange,
            onShowDatePicker = viewModel::onShowDatePicker,
            onSave = viewModel::onSaveEditor,
            onDelete = viewModel::onDeleteEditorRecord,
            onDismiss = viewModel::onDismissEditor,
        )
        if (editorState.showDatePicker) {
            IteraDatePickerDialog(
                initialDate = editorState.date,
                onConfirm = viewModel::onDateSelected,
                onDismiss = viewModel::onDismissDatePicker,
            )
        }
    }
}

@Composable
private fun DetailContent(
    state: SubjectDetailUiState,
    onBack: () -> Unit,
    onQuickMark: (AttendanceStatus) -> Unit,
    onClearToday: () -> Unit,
    onAddOtherDay: () -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
) {
    val spacing = IteraTheme.spacing
    val subject = state.subject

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
            item(key = "top") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = subject?.name ?: "Subject",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            when {
                state.isLoading -> items(2) { SkeletonCard() }

                subject == null -> item(key = "missing") {
                    EmptyState(
                        title = "Subject not found",
                        message = "It may have been deleted.",
                        actionLabel = "Go back",
                        onAction = onBack,
                    )
                }

                else -> {
                    item(key = "summary") {
                        AttendanceSummaryCard(subject = subject, summary = state.summary)
                    }
                    item(key = "today") {
                        TodaySection(
                            state = state,
                            onQuickMark = onQuickMark,
                            onClearToday = onClearToday,
                        )
                    }
                    item(key = "other-day") {
                        IteraButton(
                            text = "Mark another day",
                            onClick = onAddOtherDay,
                            variant = IteraButtonVariant.Secondary,
                            icon = Icons.Default.Add,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "history-title") {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = spacing.sm),
                        )
                    }
                    if (state.records.isEmpty()) {
                        item(key = "history-empty") {
                            Text(
                                text = "No classes recorded yet. Mark today to start.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(state.records, key = { it.id }) { record ->
                            HistoryRow(record = record, onClick = { onEditRecord(record) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceSummaryCard(subject: Subject, summary: AttendanceSummary) {
    val extra = IteraTheme.colors
    val health = attendanceHealth(summary, subject.minAttendancePercent)
    val left = absencesLeft(summary, subject.minAttendancePercent)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(IteraShapes.Card)
            .background(
                Brush.linearGradient(listOf(extra.headerGradientStart, extra.headerGradientEnd)),
            )
            .padding(IteraTheme.spacing.xl),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(IteraTheme.spacing.lg),
        ) {
            IteraProgressRing(
                progress = ((summary.percent ?: 0.0) / 100.0).toFloat(),
                diameter = 96.dp,
                strokeWidth = 10.dp,
                progressColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
            ) {
                Text(
                    text = percentText(summary.percent),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Attendance",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = if (summary.counted == 0) {
                        "No classes counted yet"
                    } else {
                        "${summary.attended} of ${summary.counted} classes attended"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
                if (health != AttendanceHealth.NO_DATA) {
                    IteraTag(text = health.label(), colors = health.colors(extra))
                }
                if (subject.minAttendancePercent > 0) {
                    val canMiss = left?.let { count ->
                        " · You can miss $count more ${if (count == 1) "class" else "classes"}"
                    }.orEmpty()
                    Text(
                        text = "Minimum ${subject.minAttendancePercent}%$canMiss",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodaySection(
    state: SubjectDetailUiState,
    onQuickMark: (AttendanceStatus) -> Unit,
    onClearToday: () -> Unit,
) {
    val todayRecord = state.todayRecord

    Column(verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md)) {
        Text(
            text = "Today · ${formatDateFull(state.today)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        IteraSegmentedControl(
            options = AttendanceStatus.entries.map { it.label() },
            selectedIndex = todayRecord?.let { AttendanceStatus.entries.indexOf(it.status) } ?: -1,
            onSelect = { onQuickMark(AttendanceStatus.entries[it]) },
        )
        if (todayRecord != null) {
            IteraButton(
                text = "Remove today's record",
                onClick = onClearToday,
                variant = IteraButtonVariant.Tertiary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HistoryRow(record: AttendanceRecord, onClick: () -> Unit) {
    IteraCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = formatDateFull(record.date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IteraTag(text = record.status.label(), colors = record.status.colors(IteraTheme.colors))
        }
        if (record.note.isNotBlank()) {
            Text(
                text = record.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun AttendanceEditorDialog(
    state: AttendanceEditorState,
    onStatusChange: (AttendanceStatus) -> Unit,
    onNoteChange: (String) -> Unit,
    onShowDatePicker: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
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
                    text = if (state.recordId == null) "Mark another day" else "Edit record",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (state.recordId == null) {
                    IteraPickerField(
                        label = "Date",
                        value = formatDateFull(state.date),
                        placeholder = "Pick a date",
                        icon = Icons.Default.DateRange,
                        onClick = onShowDatePicker,
                    )
                } else {
                    Text(
                        text = formatDateFull(state.date),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IteraSegmentedControl(
                    options = AttendanceStatus.entries.map { it.label() },
                    selectedIndex = AttendanceStatus.entries.indexOf(state.status),
                    onSelect = { onStatusChange(AttendanceStatus.entries[it]) },
                )

                IteraTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    label = "Note (optional)",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                state.error?.let { error ->
                    Text(
                        text = error.message(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                IteraButton(
                    text = "Save",
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                )
                IteraButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = IteraButtonVariant.Tertiary,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.recordId != null) {
                    IteraButton(
                        text = "Delete record",
                        onClick = onDelete,
                        variant = IteraButtonVariant.Destructive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun AttendanceError.message(): String = when (this) {
    AttendanceError.FUTURE_DATE -> "You cannot mark a day that has not happened yet."
    AttendanceError.SUBJECT_NOT_FOUND -> "This subject no longer exists."
}