package com.itera.app.ui.activities

import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivityDraft
import com.itera.app.domain.model.ActivityError
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.model.Subtask
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.LocalTimeAdjustment
import com.itera.app.domain.time.localDateTime
import com.itera.app.domain.time.resolveLocalDeadline
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class DeadlineMode { NONE, DATE_ONLY, EXACT }

sealed interface EditorError {
    data class Domain(val error: ActivityError) : EditorError
    data object DeadlineIncomplete : EditorError
}

/** Everything the editor shows. The deadline is kept as separate pieces until saving. */
data class ActivityEditorState(
    val zone: ZoneId,
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val subjectId: String? = null,
    val type: ActivityType = ActivityType.TASK,
    val customTypeLabel: String = "",
    val priority: Priority = Priority.MEDIUM,
    val deadlineMode: DeadlineMode = DeadlineMode.NONE,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    /** The deadline the activity had when the editor opened; kept unless the user changes it. */
    val originalDeadline: Deadline = Deadline.None,
    val subtasks: List<Subtask> = emptyList(),
    val reminders: List<ReminderRule> = emptyList(),
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val error: EditorError? = null,
    val isSaving: Boolean = false,
    val confirmingDelete: Boolean = false,
    val showCustomReminder: Boolean = false,
)

sealed interface DraftBuild {
    data class Ready(val draft: ActivityDraft) : DraftBuild
    data object DeadlineIncomplete : DraftBuild
}

/** Null when the chosen mode still lacks the date or the time. */
private fun ActivityEditorState.buildDeadline(): Deadline? = when (deadlineMode) {
    DeadlineMode.NONE -> Deadline.None
    DeadlineMode.DATE_ONLY -> date?.let { Deadline.DateOnly(it, zone) }
    DeadlineMode.EXACT -> {
        val pickedDate = date
        val pickedTime = time
        if (pickedDate == null || pickedTime == null) {
            null
        } else {
            val local = LocalDateTime.of(pickedDate, pickedTime)
            val original = originalDeadline
            if (original is Deadline.Exact &&
                original.zone == zone &&
                original.localDateTime() == local
            ) {
                // Untouched: keep the stored instant, even for a repeated time after a clock change.
                original
            } else {
                resolveLocalDeadline(local, zone).deadline
            }
        }
    }
}

/** Reports when the picked local time had to be moved because of a clock change. */
fun ActivityEditorState.timeAdjustment(): LocalTimeAdjustment {
    val pickedDate = date
    val pickedTime = time
    if (deadlineMode != DeadlineMode.EXACT || pickedDate == null || pickedTime == null) {
        return LocalTimeAdjustment.None
    }
    val local = LocalDateTime.of(pickedDate, pickedTime)
    val original = originalDeadline
    if (original is Deadline.Exact && original.zone == zone && original.localDateTime() == local) {
        return LocalTimeAdjustment.None
    }
    return resolveLocalDeadline(local, zone).adjustment
}

fun ActivityEditorState.toDraft(): DraftBuild {
    val deadline = buildDeadline() ?: return DraftBuild.DeadlineIncomplete
    val validReminders = when (deadline) {
        Deadline.None -> emptyList()
        is Deadline.DateOnly -> reminders.filterIsInstance<ReminderRule.DayBeforeAt>()
        is Deadline.Exact -> reminders
    }
    return DraftBuild.Ready(
        ActivityDraft(
            id = id,
            subjectId = subjectId,
            type = type,
            customTypeLabel = customTypeLabel.takeIf { type == ActivityType.OTHER },
            title = title,
            description = description,
            notes = notes,
            priority = priority,
            deadline = deadline,
            subtasks = subtasks,
            reminders = validReminders,
        ),
    )
}

/** Opens the editor on an existing activity, keeping its deadline and its reference zone. */
fun Activity.toEditorState(deviceZone: ZoneId): ActivityEditorState {
    val base = ActivityEditorState(
        zone = deviceZone,
        id = id,
        title = title,
        description = description,
        notes = notes,
        subjectId = subjectId,
        type = type,
        customTypeLabel = customTypeLabel.orEmpty(),
        priority = priority,
        originalDeadline = deadline,
        subtasks = subtasks,
        reminders = reminders,
    )
    return when (val current = deadline) {
        Deadline.None -> base
        is Deadline.DateOnly -> base.copy(
            zone = current.zone,
            deadlineMode = DeadlineMode.DATE_ONLY,
            date = current.date,
        )
        is Deadline.Exact -> {
            val local = current.localDateTime()
            base.copy(
                zone = current.zone,
                deadlineMode = DeadlineMode.EXACT,
                date = local.toLocalDate(),
                time = local.toLocalTime(),
            )
        }
    }
}