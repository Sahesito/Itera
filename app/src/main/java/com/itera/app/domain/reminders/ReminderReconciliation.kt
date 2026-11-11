package com.itera.app.domain.reminders

import java.time.Instant

/** A reminder that is currently armed in the system. */
data class ArmedReminder(
    val reminderId: String,
    val activityId: String,
    val triggerAt: Instant,
)

data class ReminderDiff(
    /** Armed reminders that no longer apply. */
    val toCancel: List<ArmedReminder>,
    /** New reminders, or ones whose time changed. Arming again replaces the old alarm. */
    val toSchedule: List<PlannedReminder>,
    /** Reminders that should have fired already but did not; deliver them late. */
    val toDeliverNow: List<ArmedReminder>,
) {
    val isEmpty: Boolean get() = toCancel.isEmpty() && toSchedule.isEmpty() && toDeliverNow.isEmpty()
}

/**
 * Compares what should be armed with what is armed. Idempotent: once the diff has been
 * applied, a second diff with the same plan is empty.
 */
fun diffReminders(plan: ReminderPlan, armed: List<ArmedReminder>, now: Instant): ReminderDiff {
    val desiredById = plan.scheduled.associateBy { it.reminderId }
    val armedById = armed.associateBy { it.reminderId }
    val skippedById = plan.skipped.associateBy { it.reminderId }

    // The alarm was due before now, the rule still exists, and the activity is not overdue yet.
    val missed = armed.filter { reminder ->
        reminder.reminderId !in desiredById &&
                !reminder.triggerAt.isAfter(now) &&
                skippedById[reminder.reminderId]?.deadlineAt?.isAfter(now) == true
    }
    val missedIds = missed.map { it.reminderId }.toSet()

    return ReminderDiff(
        toCancel = armed.filter { it.reminderId !in desiredById && it.reminderId !in missedIds },
        toSchedule = plan.scheduled.filter { armedById[it.reminderId]?.triggerAt != it.triggerAt },
        toDeliverNow = missed,
    )
}