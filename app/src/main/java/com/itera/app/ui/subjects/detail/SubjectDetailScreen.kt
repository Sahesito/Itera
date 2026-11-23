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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.data.repository.AssessmentError
import com.itera.app.data.repository.AttendanceError
import com.itera.app.data.repository.MAX_ASSESSMENT_NAME_LENGTH
import com.itera.app.data.repository.MAX_GRADE_SCALE
import com.itera.app.data.repository.ScaleError
import com.itera.app.domain.academic.AttendanceHealth
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.PassOutlook
import com.itera.app.domain.academic.absencesLeft
import com.itera.app.domain.academic.attendanceHealth
import com.itera.app.domain.model.Assessment
import com.itera.app.domain.model.AttendanceRecord
import com.itera.app.domain.model.AttendanceStatus
import com.itera.app.domain.model.Subject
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
import com.itera.app.ui.subjects.formatNumber
import com.itera.app.ui.subjects.label
import com.itera.app.ui.subjects.outlookText
import com.itera.app.ui.subjects.percentText
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.StatusColors

@Composable
fun SubjectDetailScreen(
    onBack: () -> Unit,
    viewModel: SubjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val attendanceEditor by viewModel.attendanceEditor.collectAsStateWithLifecycle()
    val assessmentEditor by viewModel.assessmentEditor.collectAsStateWithLifecycle()
    val scaleEditor by viewModel.scaleEditor.collectAsStateWithLifecycle()

    DetailContent(state = state, tab = tab, onBack = onBack, viewModel = viewModel)

    attendanceEditor?.let { editor ->
        AttendanceEditorDialog(
            state = editor,
            onStatusChange = viewModel::onStatusChange,
            onNoteChange = viewModel::onNoteChange,
            onShowDatePicker = viewModel::onShowDatePicker,
            onSave = viewModel::onSaveAttendance,
            onDelete = viewModel::onDeleteAttendance,
            onDismiss = viewModel::onDismissAttendance,
        )
        if (editor.showDatePicker) {
            IteraDatePickerDialog(
                initialDate = editor.date,
                onConfirm = viewModel::onDateSelected,
                onDismiss = viewModel::onDismissDatePicker,
            )
        }
    }

    assessmentEditor?.let { editor ->
        AssessmentEditorDialog(
            state = editor,
            gradeMax = state.subject?.gradeMax ?: 20.0,
            onNameChange = viewModel::onAssessmentNameChange,
            onWeightChange = viewModel::onAssessmentWeightChange,
            onScoreChange = viewModel::onAssessmentScoreChange,
            onSave = viewModel::onSaveAssessment,
            onDelete = viewModel::onDeleteAssessment,
            onDismiss = viewModel::onDismissAssessment,
        )
    }

    scaleEditor?.let { editor ->
        ScaleDialog(
            state = editor,
            onGradeMaxChange = viewModel::onGradeMaxChange,
            onPassingChange = viewModel::onPassingChange,
            onMinAttendanceChange = viewModel::onMinAttendanceChange,
            onSave = viewModel::onSaveScale,
            onDismiss = viewModel::onDismissScale,
        )
    }
}

@Composable
private fun DetailContent(
    state: SubjectDetailUiState,
    tab: DetailTab,
    onBack: () -> Unit,
    viewModel: SubjectDetailViewModel,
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
                        modifier = Modifier.weight(1f),
                    )
                    if (subject != null) {
                        IconButton(onClick = viewModel::onOpenScale) {
                            Icon(Icons.Default.Settings, contentDescription = "Subject rules")
                        }
                    }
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
                    item(key = "tabs") {
                        IteraSegmentedControl(
                            options = listOf("Attendance", "Grades"),
                            selectedIndex = DetailTab.entries.indexOf(tab),
                            onSelect = { viewModel.onSelectTab(DetailTab.entries[it]) },
                        )
                    }
                    when (tab) {
                        DetailTab.ATTENDANCE -> attendanceItems(state, subject, viewModel)
                        DetailTab.GRADES -> gradeItems(state, subject, viewModel)
                    }
                }
            }
        }
    }
}

// ---------- Attendance tab ----------

private fun LazyListScope.attendanceItems(
    state: SubjectDetailUiState,
    subject: Subject,
    viewModel: SubjectDetailViewModel,
) {
    item(key = "summary") {
        AttendanceSummaryCard(subject = subject, summary = state.summary)
    }
    item(key = "today") {
        TodaySection(
            state = state,
            onQuickMark = viewModel::onQuickMark,
            onClearToday = viewModel::onClearToday,
        )
    }
    item(key = "other-day") {
        IteraButton(
            text = "Mark another day",
            onClick = viewModel::onAddOtherDay,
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
            modifier = Modifier.padding(top = IteraTheme.spacing.sm),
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
            HistoryRow(record = record, onClick = { viewModel.onEditRecord(record) })
        }
    }
}

@Composable
private fun AttendanceSummaryCard(subject: Subject, summary: AttendanceSummary) {
    val extra = IteraTheme.colors
    val health = attendanceHealth(summary, subject.minAttendancePercent)
    val left = absencesLeft(summary, subject.minAttendancePercent)

    HeaderCard {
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

@Composable
private fun HeaderCard(content: @Composable () -> Unit) {
    val extra = IteraTheme.colors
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
            content()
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

// ---------- Grades tab ----------

private fun LazyListScope.gradeItems(
    state: SubjectDetailUiState,
    subject: Subject,
    viewModel: SubjectDetailViewModel,
) {
    item(key = "grade-summary") {
        GradeSummaryCard(subject = subject, summary = state.gradeSummary, outlook = state.outlook)
    }
    item(key = "grade-add") {
        IteraButton(
            text = "Add assessment",
            onClick = viewModel::onAddAssessment,
            icon = Icons.Default.Add,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item(key = "assessments-title") {
        Column(
            modifier = Modifier.padding(top = IteraTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Assessments",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Assigned ${formatNumber(state.gradeSummary.totalWeight)}% of 100%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (state.assessments.isEmpty()) {
        item(key = "assessments-empty") {
            Text(
                text = "No assessments yet. Add the exams, quizzes and projects that make up the final grade.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        items(state.assessments, key = { it.id }) { assessment ->
            AssessmentRow(
                assessment = assessment,
                gradeMax = subject.gradeMax,
                onClick = { viewModel.onEditAssessment(assessment) },
            )
        }
    }
}

@Composable
private fun GradeSummaryCard(subject: Subject, summary: GradeSummary, outlook: PassOutlook?) {
    val extra = IteraTheme.colors
    val average = summary.average
    val progress = if (average == null) 0f else (average / subject.gradeMax).toFloat().coerceIn(0f, 1f)
    val tag: Pair<String, StatusColors>? = when (outlook) {
        PassOutlook.AlreadyPassed -> "Passed" to extra.completed
        PassOutlook.Failed -> "Not passed" to extra.overdue
        is PassOutlook.OutOfReach -> "Out of reach" to extra.overdue
        else -> null
    }

    HeaderCard {
        IteraProgressRing(
            progress = progress,
            diameter = 96.dp,
            strokeWidth = 10.dp,
            progressColor = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
        ) {
            Text(
                text = average?.let { formatNumber(it) } ?: "-",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Current average",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                text = "Scale 0 to ${formatNumber(subject.gradeMax)} · Passing ${formatNumber(subject.passingGrade)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
            )
            if (tag != null) {
                IteraTag(text = tag.first, colors = tag.second)
            }
            if (outlook != null) {
                Text(
                    text = outlookText(summary, outlook, subject.gradeMax),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun AssessmentRow(assessment: Assessment, gradeMax: Double, onClick: () -> Unit) {
    IteraCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = assessment.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Weight ${formatNumber(assessment.weight)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val score = assessment.score
            if (score != null) {
                Text(
                    text = "${formatNumber(score)} / ${formatNumber(gradeMax)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                IteraTag(text = "Not graded", colors = IteraTheme.colors.noDeadline)
            }
        }
    }
}

// ---------- Dialogs ----------

@Composable
private fun DialogSurface(content: @Composable () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = IteraShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(IteraTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.lg),
            ) {
                content()
            }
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
    DialogSurface(onDismiss = onDismiss, content = {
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
            ErrorText(error.message())
        }

        IteraButton(text = "Save", onClick = onSave, modifier = Modifier.fillMaxWidth())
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
    })
}

@Composable
private fun AssessmentEditorDialog(
    state: AssessmentEditorState,
    gradeMax: Double,
    onNameChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onScoreChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val error = state.error
    val nameError = error?.takeIf {
        it == AssessmentError.BLANK_NAME || it == AssessmentError.NAME_TOO_LONG
    }
    val weightError = error?.takeIf {
        it == AssessmentError.INVALID_WEIGHT || it == AssessmentError.WEIGHT_EXCEEDS_TOTAL
    }
    val scoreError = error?.takeIf { it == AssessmentError.INVALID_SCORE }
    val otherError = error?.takeIf { it != nameError && it != weightError && it != scoreError }

    DialogSurface(onDismiss = onDismiss, content = {
        Text(
            text = if (state.id == null) "New assessment" else "Edit assessment",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        IteraTextField(
            value = state.name,
            onValueChange = onNameChange,
            label = "Name",
            placeholder = "Midterm exam",
            errorMessage = nameError?.message(gradeMax),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = state.weightText,
            onValueChange = onWeightChange,
            label = "Weight (%)",
            helperText = "Share of the final grade",
            errorMessage = weightError?.message(gradeMax),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = state.scoreText,
            onValueChange = onScoreChange,
            label = "Score (optional)",
            helperText = "Leave empty until it is graded (0 to ${formatNumber(gradeMax)})",
            errorMessage = scoreError?.message(gradeMax),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )

        otherError?.let { ErrorText(it.message(gradeMax)) }

        IteraButton(text = "Save", onClick = onSave, modifier = Modifier.fillMaxWidth())
        IteraButton(
            text = "Cancel",
            onClick = onDismiss,
            variant = IteraButtonVariant.Tertiary,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.id != null) {
            IteraButton(
                text = "Delete assessment",
                onClick = onDelete,
                variant = IteraButtonVariant.Destructive,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    })
}

@Composable
private fun ScaleDialog(
    state: ScaleEditorState,
    onGradeMaxChange: (String) -> Unit,
    onPassingChange: (String) -> Unit,
    onMinAttendanceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val error = state.error

    DialogSurface(onDismiss = onDismiss, content = {
        Text(
            text = "Subject rules",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        IteraTextField(
            value = state.gradeMaxText,
            onValueChange = onGradeMaxChange,
            label = "Highest grade",
            helperText = "For example 20 or 100",
            errorMessage = error?.takeIf { it == ScaleError.INVALID_MAX }?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = state.passingText,
            onValueChange = onPassingChange,
            label = "Passing grade",
            errorMessage = error?.takeIf { it == ScaleError.INVALID_PASSING }?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = state.minAttendanceText,
            onValueChange = onMinAttendanceChange,
            label = "Minimum attendance (%)",
            helperText = "Use 0 if the subject has no minimum",
            errorMessage = error?.takeIf { it == ScaleError.INVALID_ATTENDANCE }?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )

        error
            ?.takeIf { it == ScaleError.SCORE_ABOVE_NEW_MAX || it == ScaleError.SUBJECT_NOT_FOUND }
            ?.let { ErrorText(it.message()) }

        IteraButton(text = "Save", onClick = onSave, modifier = Modifier.fillMaxWidth())
        IteraButton(
            text = "Cancel",
            onClick = onDismiss,
            variant = IteraButtonVariant.Tertiary,
            modifier = Modifier.fillMaxWidth(),
        )
    })
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

private fun AttendanceError.message(): String = when (this) {
    AttendanceError.FUTURE_DATE -> "You cannot mark a day that has not happened yet."
    AttendanceError.SUBJECT_NOT_FOUND -> "This subject no longer exists."
}

private fun AssessmentError.message(gradeMax: Double): String = when (this) {
    AssessmentError.BLANK_NAME -> "Enter a name"
    AssessmentError.NAME_TOO_LONG -> "Use at most $MAX_ASSESSMENT_NAME_LENGTH characters"
    AssessmentError.INVALID_WEIGHT -> "Enter a weight above 0 and up to 100"
    AssessmentError.WEIGHT_EXCEEDS_TOTAL -> "The weights of this subject would add up to more than 100%"
    AssessmentError.INVALID_SCORE -> "Enter a score from 0 to ${formatNumber(gradeMax)}"
    AssessmentError.SUBJECT_NOT_FOUND -> "This subject no longer exists."
    AssessmentError.ASSESSMENT_NOT_FOUND -> "This assessment no longer exists."
}

private fun ScaleError.message(): String = when (this) {
    ScaleError.INVALID_MAX -> "Use a number above 0 and up to ${formatNumber(MAX_GRADE_SCALE)}"
    ScaleError.INVALID_PASSING -> "The passing grade must be above 0 and not higher than the highest grade"
    ScaleError.INVALID_ATTENDANCE -> "Use a number from 0 to 100"
    ScaleError.SCORE_ABOVE_NEW_MAX -> "A saved score is higher than this highest grade. Lower or remove it first."
    ScaleError.SUBJECT_NOT_FOUND -> "This subject no longer exists."
}