package com.itera.app.domain.model

import com.itera.app.domain.time.Deadline
import java.time.Instant
import java.time.LocalTime

const val MAX_ACTIVITY_TITLE_LENGTH = 120
const val MAX_CUSTOM_TYPE_LABEL_LENGTH = 40
const val MAX_REMINDER_MINUTES = 60 * 24 * 30

data class Subtask(val id: String, val title: String, val isDone: Boolean = false)

/** A reminder rule. It is recalculated whenever the deadline changes. */
sealed interface ReminderRule {
    val id: String
    val isEnabled: Boolean

    /** Fires [minutes] before an exact deadline. */
    data class BeforeDeadline(
        override val id: String,
        val minutes: Int,
        override val isEnabled: Boolean = true,
    ) : ReminderRule

    /** Fires the day before the deadline at a fixed local [timeOfDay]. */
    data class DayBeforeAt(
        override val id: String,
        val timeOfDay: LocalTime,
        override val isEnabled: Boolean = true,
    ) : ReminderRule
}

/** Everything the user can edit. A null [id] means a new activity. */
data class ActivityDraft(
    val id: String? = null,
    val subjectId: String? = null,
    val type: ActivityType = ActivityType.TASK,
    val customTypeLabel: String? = null,
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val priority: Priority = Priority.MEDIUM,
    val deadline: Deadline = Deadline.None,
    val subtasks: List<Subtask> = emptyList(),
    val reminders: List<ReminderRule> = emptyList(),
)

data class Activity(
    val id: String,
    val subjectId: String?,
    val type: ActivityType,
    val customTypeLabel: String?,
    val title: String,
    val description: String,
    val notes: String,
    val priority: Priority,
    val isCompleted: Boolean,
    val completedAt: Instant?,
    val deadline: Deadline,
    val subtasks: List<Subtask>,
    val reminders: List<ReminderRule>,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** Lightweight version for lists. */
data class ActivitySummary(
    val id: String,
    val subjectId: String?,
    val type: ActivityType,
    val customTypeLabel: String?,
    val title: String,
    val priority: Priority,
    val isCompleted: Boolean,
    val deadline: Deadline,
    val subtasksTotal: Int = 0,
    val subtasksDone: Int = 0,
)

fun Activity.toDraft() = ActivityDraft(
    id = id,
    subjectId = subjectId,
    type = type,
    customTypeLabel = customTypeLabel,
    title = title,
    description = description,
    notes = notes,
    priority = priority,
    deadline = deadline,
    subtasks = subtasks,
    reminders = reminders,
)

enum class ActivityError {
    BLANK_TITLE,
    TITLE_TOO_LONG,
    CUSTOM_LABEL_TOO_LONG,
    REMINDERS_NEED_DEADLINE,
    REMINDER_NEEDS_EXACT_TIME,
    INVALID_REMINDER,
    SUBJECT_NOT_FOUND,
    ACTIVITY_NOT_FOUND,
}

/** Rules that need no database. Returns the first problem found, or null if the draft is valid. */
fun ActivityDraft.validate(): ActivityError? {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return ActivityError.BLANK_TITLE
    if (cleanTitle.length > MAX_ACTIVITY_TITLE_LENGTH) return ActivityError.TITLE_TOO_LONG
    if (type == ActivityType.OTHER &&
        (customTypeLabel?.trim()?.length ?: 0) > MAX_CUSTOM_TYPE_LABEL_LENGTH
    ) {
        return ActivityError.CUSTOM_LABEL_TOO_LONG
    }
    if (reminders.isNotEmpty() && deadline == Deadline.None) {
        return ActivityError.REMINDERS_NEED_DEADLINE
    }
    for (rule in reminders) {
        if (rule is ReminderRule.BeforeDeadline) {
            if (rule.minutes !in 1..MAX_REMINDER_MINUTES) return ActivityError.INVALID_REMINDER
            if (deadline is Deadline.DateOnly) return ActivityError.REMINDER_NEEDS_EXACT_TIME
        }
    }
    return null
}