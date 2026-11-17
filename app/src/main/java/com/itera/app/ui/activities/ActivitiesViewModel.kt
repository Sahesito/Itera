package com.itera.app.ui.activities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itera.app.data.repository.ActivityRepository
import com.itera.app.data.repository.SaveActivityResult
import com.itera.app.data.repository.SubjectRepository
import com.itera.app.domain.model.ActivitySummary
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.model.Subject
import com.itera.app.domain.model.Subtask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.itera.app.data.preferences.PreferencesRepository
import com.itera.app.data.time.TimeTicker
import com.itera.app.domain.time.DefaultWarningWindow
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

data class ActivityRow(val activity: ActivitySummary, val subject: Subject?)

data class ActivitiesUiState(
    val isLoading: Boolean = true,
    val rows: List<ActivityRow> = emptyList(),
    val activeSubjects: List<Subject> = emptyList(),
    val archivedSubjects: List<Subject> = emptyList(),
    val now: Instant = Instant.EPOCH,
    val zone: ZoneId = ZoneOffset.UTC,
    val warningWindow: Duration = DefaultWarningWindow,
)

sealed interface ActivityEvent {
    data class Completed(val id: String, val title: String) : ActivityEvent
}

@HiltViewModel
class ActivitiesViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    subjectRepository: SubjectRepository,
    preferencesRepository: PreferencesRepository,
    timeTicker: TimeTicker,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<ActivitiesUiState> = combine(
        activityRepository.observeSummaries(),
        subjectRepository.activeSubjects,
        subjectRepository.archivedSubjects,
        preferencesRepository.preferences,
        timeTicker.ticks(),
    ) { activities, active, archived, preferences, now ->
        val subjectsById = (active + archived).associateBy { it.id }
        ActivitiesUiState(
            isLoading = false,
            rows = activities.map { ActivityRow(it, subjectsById[it.subjectId]) },
            activeSubjects = active,
            archivedSubjects = archived,
            now = now,
            zone = clock.zone,
            warningWindow = preferences.warningWindow,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivitiesUiState(),
    )

    private val _editor = MutableStateFlow<ActivityEditorState?>(null)
    val editor: StateFlow<ActivityEditorState?> = _editor.asStateFlow()
    private val _events = MutableSharedFlow<ActivityEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ActivityEvent> = _events.asSharedFlow()
    private fun edit(change: (ActivityEditorState) -> ActivityEditorState) {
        _editor.update { current -> current?.let(change) }
    }

    // ---- Opening and closing ----

    fun onNewClick() {
        _editor.value = ActivityEditorState(zone = clock.zone)
    }

    /** Opens the editor with the day already chosen; the time is left for the user to pick. */
    fun onNewClickOn(date: LocalDate) {
        _editor.value = ActivityEditorState(
            zone = clock.zone,
            deadlineMode = DeadlineMode.EXACT,
            date = date,
        )
    }
    fun onEditClick(id: String) {
        viewModelScope.launch {
            activityRepository.get(id)?.let { _editor.value = it.toEditorState(clock.zone) }
        }
    }

    fun onEditorDismiss() {
        _editor.value = null
    }

    // ---- Fields ----

    fun onTitleChange(value: String) = edit { it.copy(title = value, error = null) }
    fun onDescriptionChange(value: String) = edit { it.copy(description = value) }
    fun onNotesChange(value: String) = edit { it.copy(notes = value) }
    fun onSubjectSelect(subjectId: String?) = edit { it.copy(subjectId = subjectId) }
    fun onTypeSelect(type: ActivityType) = edit { it.copy(type = type, error = null) }
    fun onCustomTypeLabelChange(value: String) = edit { it.copy(customTypeLabel = value, error = null) }
    fun onPriorityChange(priority: Priority) = edit { it.copy(priority = priority) }

    // ---- Deadline ----

    fun onDeadlineModeChange(mode: DeadlineMode) = edit { state ->
        state.copy(
            deadlineMode = mode,
            reminders = state.reminders.filter { rule ->
                mode == DeadlineMode.EXACT ||
                        (mode == DeadlineMode.DATE_ONLY && rule is ReminderRule.DayBeforeAt)
            },
            error = null,
        )
    }

    fun onShowDatePicker() = edit { it.copy(showDatePicker = true) }
    fun onDismissDatePicker() = edit { it.copy(showDatePicker = false) }
    fun onDateSelected(date: LocalDate) =
        edit { it.copy(date = date, showDatePicker = false, error = null) }

    fun onShowTimePicker() = edit { it.copy(showTimePicker = true) }
    fun onDismissTimePicker() = edit { it.copy(showTimePicker = false) }
    fun onTimeSelected(time: LocalTime) =
        edit { it.copy(time = time, showTimePicker = false, error = null) }

    // ---- Reminders and subtasks ----
    fun onShowCustomReminder() = edit { it.copy(showCustomReminder = true) }

    fun onDismissCustomReminder() = edit { it.copy(showCustomReminder = false) }

    fun onAddReminder(rule: ReminderRule) = edit { state ->
        val reminders = if (state.reminders.any { it.sameTimingAs(rule) }) {
            state.reminders
        } else {
            state.reminders + rule
        }
        state.copy(reminders = reminders, showCustomReminder = false, error = null)
    }

    fun onRemoveReminder(id: String) = edit { state ->
        state.copy(reminders = state.reminders.filterNot { it.id == id })
    }

    fun onReminderPresetToggle(preset: ReminderPreset) =
        edit { it.copy(reminders = it.reminders.togglePreset(preset), error = null) }

    fun onAddSubtask() = edit {
        it.copy(subtasks = it.subtasks + Subtask(id = UUID.randomUUID().toString(), title = ""))
    }

    fun onSubtaskTitleChange(id: String, title: String) = edit { state ->
        state.copy(subtasks = state.subtasks.map { if (it.id == id) it.copy(title = title) else it })
    }

    fun onRemoveSubtask(id: String) = edit { state ->
        state.copy(subtasks = state.subtasks.filterNot { it.id == id })
    }

    // ---- Completing, deleting and checklist ----

    fun onToggleCompleted(row: ActivityRow, completed: Boolean) {
        viewModelScope.launch {
            activityRepository.setCompleted(row.activity.id, completed)
            if (completed) {
                _events.tryEmit(ActivityEvent.Completed(row.activity.id, row.activity.title))
            }
        }
    }

    fun onUndoComplete(id: String) {
        viewModelScope.launch { activityRepository.setCompleted(id, completed = false) }
    }

    fun onSubtaskDoneChange(id: String, done: Boolean) = edit { state ->
        state.copy(subtasks = state.subtasks.map { if (it.id == id) it.copy(isDone = done) else it })
    }

    fun onDeleteRequest() = edit { it.copy(confirmingDelete = true) }

    fun onDeleteCancel() = edit { it.copy(confirmingDelete = false) }

    fun onDeleteConfirm() {
        val id = _editor.value?.id ?: return
        viewModelScope.launch {
            activityRepository.delete(id)
            _editor.value = null
        }
    }

    // ---- Saving ----

    fun onSave() {
        val state = _editor.value ?: return
        if (state.isSaving) return

        when (val build = state.toDraft()) {
            DraftBuild.DeadlineIncomplete ->
                edit { it.copy(error = EditorError.DeadlineIncomplete) }

            is DraftBuild.Ready -> {
                edit { it.copy(isSaving = true, error = null) }
                viewModelScope.launch {
                    when (val result = activityRepository.save(build.draft)) {
                        is SaveActivityResult.Saved -> _editor.value = null
                        is SaveActivityResult.Invalid ->
                            edit { it.copy(isSaving = false, error = EditorError.Domain(result.error)) }
                    }
                }
            }
        }
    }
}