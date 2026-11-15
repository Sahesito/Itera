package com.itera.app.domain.reminders

import com.itera.app.domain.model.Activity
import com.itera.app.domain.time.effectiveInstant
import java.time.Instant

/**
 * Last check before showing a reminder. An alarm can fire after the activity was completed,
 * deleted, edited or after its deadline, and none of those should produce a notification.
 */
fun isReminderRelevant(activity: Activity?, reminderId: String, now: Instant): Boolean {
    if (activity == null || activity.isCompleted) return false
    val rule = activity.reminders.firstOrNull { it.id == reminderId } ?: return false
    if (!rule.isEnabled) return false
    val deadlineAt = activity.deadline.effectiveInstant() ?: return false
    return deadlineAt.isAfter(now)
}