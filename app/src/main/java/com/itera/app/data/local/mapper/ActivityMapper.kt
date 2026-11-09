package com.itera.app.data.local.mapper

import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.ReminderEntity
import com.itera.app.data.local.entity.SubtaskEntity
import com.itera.app.data.local.relation.ActivityWithDetails
import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivitySummary
import com.itera.app.domain.model.ReminderKind
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.model.Subtask
import java.time.Instant
import java.time.LocalTime

fun ReminderEntity.toRule(): ReminderRule = when (kind) {
    ReminderKind.BEFORE_DEADLINE -> ReminderRule.BeforeDeadline(
        id = id,
        minutes = checkNotNull(offsetMinutes) { "BEFORE_DEADLINE reminder without offset" },
        isEnabled = isEnabled,
    )
    ReminderKind.DAY_BEFORE_AT -> ReminderRule.DayBeforeAt(
        id = id,
        timeOfDay = LocalTime.ofSecondOfDay(
            checkNotNull(timeOfDayMinutes) { "DAY_BEFORE_AT reminder without time" } * 60L,
        ),
        isEnabled = isEnabled,
    )
}

fun ReminderRule.toEntity(activityId: String): ReminderEntity = when (this) {
    is ReminderRule.BeforeDeadline -> ReminderEntity(
        id = id,
        activityId = activityId,
        kind = ReminderKind.BEFORE_DEADLINE,
        offsetMinutes = minutes,
        isEnabled = isEnabled,
    )
    is ReminderRule.DayBeforeAt -> ReminderEntity(
        id = id,
        activityId = activityId,
        kind = ReminderKind.DAY_BEFORE_AT,
        timeOfDayMinutes = timeOfDay.hour * 60 + timeOfDay.minute,
        isEnabled = isEnabled,
    )
}

fun SubtaskEntity.toDomain() = Subtask(id = id, title = title, isDone = isDone)

fun ActivityEntity.toSummary(subtasksTotal: Int = 0, subtasksDone: Int = 0) = ActivitySummary(
    id = id,
    subjectId = subjectId,
    type = type,
    customTypeLabel = customTypeLabel,
    title = title,
    priority = priority,
    isCompleted = isCompleted,
    deadline = deadline(),
    subtasksTotal = subtasksTotal,
    subtasksDone = subtasksDone,
)

fun ActivityWithDetails.toDomain() = Activity(
    id = activity.id,
    subjectId = activity.subjectId,
    type = activity.type,
    customTypeLabel = activity.customTypeLabel,
    title = activity.title,
    description = activity.description,
    notes = activity.notes,
    priority = activity.priority,
    isCompleted = activity.isCompleted,
    completedAt = activity.completedAtMs?.let(Instant::ofEpochMilli),
    deadline = activity.deadline(),
    subtasks = subtasks.sortedBy { it.position }.map { it.toDomain() },
    reminders = reminders.sortedBy { it.id }.map { it.toRule() },
    createdAt = Instant.ofEpochMilli(activity.createdAtMs),
    updatedAt = Instant.ofEpochMilli(activity.updatedAtMs),
)