package com.itera.app.ui.activities

import com.itera.app.domain.model.ReminderRule
import java.time.LocalTime
import java.util.UUID

val DefaultDayBeforeTime: LocalTime = LocalTime.of(21, 0)

/** The ready-made reminders offered in the editor. All of them start switched off. */
enum class ReminderPreset(val needsExactTime: Boolean) {
    DAY_BEFORE(needsExactTime = false),
    TWO_HOURS(needsExactTime = true),
    ONE_HOUR(needsExactTime = true),
    THIRTY_MINUTES(needsExactTime = true),
    ;

    fun matches(rule: ReminderRule): Boolean = when (this) {
        DAY_BEFORE -> rule is ReminderRule.DayBeforeAt && rule.timeOfDay == DefaultDayBeforeTime
        TWO_HOURS -> rule is ReminderRule.BeforeDeadline && rule.minutes == 120
        ONE_HOUR -> rule is ReminderRule.BeforeDeadline && rule.minutes == 60
        THIRTY_MINUTES -> rule is ReminderRule.BeforeDeadline && rule.minutes == 30
    }

    fun newRule(): ReminderRule {
        val id = UUID.randomUUID().toString()
        return when (this) {
            DAY_BEFORE -> ReminderRule.DayBeforeAt(id, DefaultDayBeforeTime)
            TWO_HOURS -> ReminderRule.BeforeDeadline(id, 120)
            ONE_HOUR -> ReminderRule.BeforeDeadline(id, 60)
            THIRTY_MINUTES -> ReminderRule.BeforeDeadline(id, 30)
        }
    }
}

/** Adds the preset's rule, or removes it if it is already there. */
fun List<ReminderRule>.togglePreset(preset: ReminderPreset): List<ReminderRule> =
    if (any { preset.matches(it) }) filterNot { preset.matches(it) } else this + preset.newRule()

/** Presets that make sense for the given deadline mode. */
fun presetsFor(mode: DeadlineMode): List<ReminderPreset> = when (mode) {
    DeadlineMode.NONE -> emptyList()
    DeadlineMode.DATE_ONLY -> ReminderPreset.entries.filter { !it.needsExactTime }
    DeadlineMode.EXACT -> ReminderPreset.entries
}