package com.itera.app.domain.reminders

import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.effectiveInstant
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** A reminder that should be armed to fire at [triggerAt]. */
data class PlannedReminder(
    val reminderId: String,
    val activityId: String,
    val triggerAt: Instant,
)

/** A reminder whose time has already passed; it is not armed. */
data class SkippedReminder(
    val reminderId: String,
    val activityId: String,
    val triggerAt: Instant,
    /** When the activity counts as overdue, used to decide whether a missed reminder still matters. */
    val deadlineAt: Instant?,
)

data class ReminderPlan(
    val scheduled: List<PlannedReminder> = emptyList(),
    val skipped: List<SkippedReminder> = emptyList(),
) {
    operator fun plus(other: ReminderPlan) =
        ReminderPlan(scheduled + other.scheduled, skipped + other.skipped)
}

/**
 * The moment a rule fires, or null when the rule cannot apply to this deadline
 * (for example "minutes before" on a deadline without an exact time).
 */
fun reminderTrigger(rule: ReminderRule, deadline: Deadline, zone: ZoneId): Instant? = when (rule) {
    is ReminderRule.BeforeDeadline ->
        (deadline as? Deadline.Exact)?.instant?.minus(Duration.ofMinutes(rule.minutes.toLong()))

    is ReminderRule.DayBeforeAt -> {
        val dueDate: LocalDate? = when (deadline) {
            Deadline.None -> null
            is Deadline.DateOnly -> deadline.date
            is Deadline.Exact -> deadline.instant.atZone(zone).toLocalDate()
        }
        dueDate
            ?.minusDays(1)
            ?.atTime(rule.timeOfDay)
            ?.let { ZonedDateTime.ofLocal(it, zone, null).toInstant() }
    }
}

/** Pure function: the same inputs always give the same plan. */
fun planReminders(activity: Activity, now: Instant, zone: ZoneId): ReminderPlan {
    if (activity.isCompleted) return ReminderPlan()

    val scheduled = mutableListOf<PlannedReminder>()
    val skipped = mutableListOf<SkippedReminder>()
    val deadlineAt = activity.deadline.effectiveInstant()

    for (rule in activity.reminders) {
        if (!rule.isEnabled) continue
        val trigger = reminderTrigger(rule, activity.deadline, zone) ?: continue
        if (trigger.isAfter(now)) {
            scheduled += PlannedReminder(rule.id, activity.id, trigger)
        } else {
            skipped += SkippedReminder(rule.id, activity.id, trigger, deadlineAt)
        }
    }
    return ReminderPlan(scheduled.sortedBy { it.triggerAt }, skipped)
}