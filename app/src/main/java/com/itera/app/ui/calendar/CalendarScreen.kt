package com.itera.app.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Subject
import com.itera.app.domain.time.TemporalState
import com.itera.app.ui.activities.ActivitiesUiState
import com.itera.app.ui.activities.ActivitiesViewModel
import com.itera.app.ui.activities.ActivityEditorSheet
import com.itera.app.ui.activities.ActivityRow
import com.itera.app.ui.activities.UndoCompletionEffect
import com.itera.app.ui.activities.label
import com.itera.app.ui.activities.temporalStateLabel
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraChoiceChip
import com.itera.app.ui.components.IteraSegmentedControl
import com.itera.app.ui.components.SkeletonCard
import com.itera.app.ui.components.themedAccent
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.subjectColorById
import com.itera.app.ui.today.dueDate
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarScreen(
    calendarViewModel: CalendarViewModel = hiltViewModel(),
    activitiesViewModel: ActivitiesViewModel = hiltViewModel(),
) {
    val calendar by calendarViewModel.state.collectAsStateWithLifecycle()
    val data by activitiesViewModel.uiState.collectAsStateWithLifecycle()
    val editor by activitiesViewModel.editor.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilters by rememberSaveable { mutableStateOf(false) }

    UndoCompletionEffect(activitiesViewModel, snackbarHostState)

    Box(modifier = Modifier.fillMaxSize()) {
        CalendarContent(
            calendar = calendar,
            data = data,
            calendarViewModel = calendarViewModel,
            onShowFilters = { showFilters = true },
            onAdd = { activitiesViewModel.onNewClickOn(calendar.selectedDate) },
            onActivityClick = activitiesViewModel::onEditClick,
            onToggleCompleted = activitiesViewModel::onToggleCompleted,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    editor?.let { editorState ->
        val selectable = data.activeSubjects +
                data.archivedSubjects.filter { it.id == editorState.subjectId }
        ActivityEditorSheet(
            state = editorState,
            subjects = selectable,
            viewModel = activitiesViewModel,
        )
    }

    if (showFilters) {
        FilterSheet(
            filter = calendar.filter,
            subjects = data.activeSubjects + data.archivedSubjects,
            onToggleSubject = calendarViewModel::onToggleSubject,
            onToggleType = calendarViewModel::onToggleType,
            onToggleState = calendarViewModel::onToggleState,
            onClear = calendarViewModel::onClearFilters,
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun CalendarContent(
    calendar: CalendarUiState,
    data: ActivitiesUiState,
    calendarViewModel: CalendarViewModel,
    onShowFilters: () -> Unit,
    onAdd: () -> Unit,
    onActivityClick: (String) -> Unit,
    onToggleCompleted: (ActivityRow, Boolean) -> Unit,
) {
    val spacing = IteraTheme.spacing
    val zone = data.zone
    val firstDayOfWeek = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val today = remember(data.now, zone) {
        if (data.isLoading) LocalDate.now() else data.now.atZone(zone).toLocalDate()
    }
    val filtered = remember(data.rows, calendar.filter, data.now, data.warningWindow) {
        data.rows.applyFilter(calendar.filter, data.now, data.warningWindow)
    }
    val byDate = remember(filtered, zone) {
        filtered.groupBy { dueDate(it.activity.deadline, zone) }
    }
    fun agenda(date: LocalDate) = agendaFor(date, byDate[date].orEmpty(), zone)

    val title = remember(calendar.mode, calendar.selectedDate, firstDayOfWeek) {
        calendarTitle(calendar.mode, calendar.selectedDate, firstDayOfWeek)
    }
    val activeFilters =
        calendar.filter.subjectIds.size + calendar.filter.types.size + calendar.filter.states.size

    val itemContent: @Composable (ActivityRow, Modifier) -> Unit = { row, modifier ->
        AgendaItem(
            row = row,
            now = data.now,
            zone = zone,
            warningWindow = data.warningWindow,
            onClick = { onActivityClick(row.activity.id) },
            onToggleCompleted = { onToggleCompleted(row, it) },
            modifier = modifier,
        )
    }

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
            item(key = "title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = calendarViewModel::onPrevious) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    }
                    IconButton(onClick = calendarViewModel::onNext) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    }
                }
            }

            item(key = "mode") {
                IteraSegmentedControl(
                    options = listOf("Day", "Week", "Month"),
                    selectedIndex = CalendarMode.entries.indexOf(calendar.mode),
                    onSelect = { calendarViewModel.onModeChange(CalendarMode.entries[it]) },
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    IteraButton(
                        text = "Today",
                        onClick = calendarViewModel::onToday,
                        variant = IteraButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    IteraButton(
                        text = if (activeFilters > 0) "Filters ($activeFilters)" else "Filters",
                        onClick = onShowFilters,
                        variant = IteraButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    IteraButton(
                        text = "Add",
                        onClick = onAdd,
                        icon = Icons.Default.Add,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (data.isLoading) {
                items(3) { SkeletonCard() }
            } else {
                when (calendar.mode) {
                    CalendarMode.MONTH -> {
                        item(key = "month") {
                            MonthGrid(
                                selectedDate = calendar.selectedDate,
                                today = today,
                                firstDayOfWeek = firstDayOfWeek,
                                summaryFor = { summarize(agenda(it)) },
                                onDateSelect = calendarViewModel::onDateSelect,
                            )
                        }
                        item(key = "header-selected") {
                            DayHeader(
                                date = calendar.selectedDate,
                                today = today,
                                summary = summarize(agenda(calendar.selectedDate)),
                            )
                        }
                        agendaItems(calendar.selectedDate, agenda(calendar.selectedDate), itemContent)
                    }

                    CalendarMode.WEEK -> weekDays(calendar.selectedDate, firstDayOfWeek).forEach { day ->
                        item(key = "week-header-$day") {
                            DayHeader(
                                date = day,
                                today = today,
                                summary = summarize(agenda(day)),
                                onClick = { calendarViewModel.onOpenDay(day) },
                            )
                        }
                        agendaItems(day, agenda(day), itemContent)
                    }

                    CalendarMode.DAY -> {
                        item(key = "header-day") {
                            DayHeader(
                                date = calendar.selectedDate,
                                today = today,
                                summary = summarize(agenda(calendar.selectedDate)),
                            )
                        }
                        agendaItems(calendar.selectedDate, agenda(calendar.selectedDate), itemContent)
                    }
                }
            }
        }
    }
}

// ---------- Filters ----------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    filter: CalendarFilter,
    subjects: List<Subject>,
    onToggleSubject: (String) -> Unit,
    onToggleType: (ActivityType) -> Unit,
    onToggleState: (TemporalState) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = IteraTheme.spacing

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = IteraShapes.Sheet,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Text(
                text = "Filters",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            FilterGroup("Subject") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IteraChoiceChip(
                        label = "No subject",
                        selected = NO_SUBJECT in filter.subjectIds,
                        onClick = { onToggleSubject(NO_SUBJECT) },
                        role = Role.Checkbox,
                    )
                    subjects.forEach { subject ->
                        IteraChoiceChip(
                            label = subject.name,
                            selected = subject.id in filter.subjectIds,
                            onClick = { onToggleSubject(subject.id) },
                            dotColor = subjectColorById(subject.colorId).themedAccent(),
                            role = Role.Checkbox,
                        )
                    }
                }
            }

            FilterGroup("Type") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActivityType.entries.forEach { type ->
                        IteraChoiceChip(
                            label = type.label(),
                            selected = type in filter.types,
                            onClick = { onToggleType(type) },
                            role = Role.Checkbox,
                        )
                    }
                }
            }

            FilterGroup("Status") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TemporalState.entries.forEach { state ->
                        IteraChoiceChip(
                            label = temporalStateLabel(state),
                            selected = state in filter.states,
                            onClick = { onToggleState(state) },
                            role = Role.Checkbox,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                IteraButton(
                    text = "Clear all",
                    onClick = onClear,
                    variant = IteraButtonVariant.Secondary,
                    enabled = filter.isActive,
                    modifier = Modifier.weight(1f),
                )
                IteraButton(
                    text = "Done",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}