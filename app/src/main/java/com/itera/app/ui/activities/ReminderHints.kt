package com.itera.app.ui.activities

import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.reminders.reminderTrigger
import java.time.Instant
import java.time.ZoneId

/**
 * The selected reminders whose time has already passed, so the editor can say they will be
 * skipped instead of dropping them silently. Empty while the deadline is still incomplete.
 */
fun ActivityEditorState.skippedReminders(now: Instant, deviceZone: ZoneId): List<ReminderRule> {
    val draft = (toDraft() as? DraftBuild.Ready)?.draft ?: return emptyList()
    return draft.reminders.filter { rule ->
        val trigger = reminderTrigger(rule, draft.deadline, deviceZone)
        trigger != null && !trigger.isAfter(now)
    }
}

/** Short lowercase description for use inside a sentence. */
fun reminderLabel(rule: ReminderRule): String = when (rule) {
    is ReminderRule.DayBeforeAt -> "day before at ${formatTimeShort(rule.timeOfDay)}"
    is ReminderRule.BeforeDeadline -> "${minutesText(rule.minutes)} before"
}

private fun minutesText(minutes: Int): String = when {
    minutes % 1_440 == 0 -> {
        val days = minutes / 1_440
        if (days == 1) "1 day" else "$days days"
    }
    minutes % 60 == 0 -> {
        val hours = minutes / 60
        if (hours == 1) "1 hour" else "$hours hours"
    }
    minutes == 1 -> "1 minute"
    else -> "$minutes minutes"
}