package com.itera.app.ui.activities

import com.itera.app.domain.model.MAX_REMINDER_MINUTES
import com.itera.app.domain.model.ReminderRule
import java.time.LocalTime
import java.util.UUID

enum class ReminderUnit(val minutes: Long) {
    MINUTES(1),
    HOURS(60),
    DAYS(1_440),
}

/** Null when the amount is missing or falls outside 1 minute to 30 days. */
fun customBeforeRule(amount: Int?, unit: ReminderUnit): ReminderRule.BeforeDeadline? {
    val minutes = (amount ?: return null).toLong() * unit.minutes
    if (minutes !in 1..MAX_REMINDER_MINUTES.toLong()) return null
    return ReminderRule.BeforeDeadline(UUID.randomUUID().toString(), minutes.toInt())
}

fun customDayBeforeRule(time: LocalTime): ReminderRule.DayBeforeAt =
    ReminderRule.DayBeforeAt(UUID.randomUUID().toString(), time)

/** Two rules that fire at the same moment are the same reminder, whatever their ids are. */
fun ReminderRule.sameTimingAs(other: ReminderRule): Boolean = when (this) {
    is ReminderRule.BeforeDeadline -> other is ReminderRule.BeforeDeadline && other.minutes == minutes
    is ReminderRule.DayBeforeAt -> other is ReminderRule.DayBeforeAt && other.timeOfDay == timeOfDay
}