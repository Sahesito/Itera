package com.itera.app.ui.activities

import com.itera.app.domain.model.ReminderRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class CustomReminderTest {

    @Test
    fun amounts_are_converted_to_minutes_by_unit() {
        assertEquals(90, customBeforeRule(90, ReminderUnit.MINUTES)!!.minutes)
        assertEquals(120, customBeforeRule(2, ReminderUnit.HOURS)!!.minutes)
        assertEquals(1_440, customBeforeRule(1, ReminderUnit.DAYS)!!.minutes)
    }

    @Test
    fun amounts_outside_one_minute_to_thirty_days_are_rejected() {
        assertNull(customBeforeRule(null, ReminderUnit.MINUTES))
        assertNull(customBeforeRule(0, ReminderUnit.HOURS))
        assertNull(customBeforeRule(31, ReminderUnit.DAYS))
        assertNotNull(customBeforeRule(30, ReminderUnit.DAYS))
    }

    @Test
    fun a_day_before_rule_keeps_the_chosen_time() {
        assertEquals(LocalTime.of(12, 0), customDayBeforeRule(LocalTime.of(12, 0)).timeOfDay)
    }

    @Test
    fun rules_with_the_same_timing_are_the_same_reminder() {
        val a = ReminderRule.BeforeDeadline("a", 90)
        val b = ReminderRule.BeforeDeadline("b", 90)
        val c = ReminderRule.BeforeDeadline("c", 60)
        val dayBefore = ReminderRule.DayBeforeAt("d", LocalTime.of(21, 0))

        assertTrue(a.sameTimingAs(b))
        assertFalse(a.sameTimingAs(c))
        assertTrue(dayBefore.sameTimingAs(ReminderRule.DayBeforeAt("e", LocalTime.of(21, 0))))
        assertFalse(a.sameTimingAs(dayBefore))
    }

    @Test
    fun a_custom_reminder_equal_to_a_preset_counts_as_that_preset() {
        val custom = customBeforeRule(2, ReminderUnit.HOURS)!!

        assertTrue(ReminderPreset.TWO_HOURS.matches(custom))
    }

    @Test
    fun labels_use_days_hours_or_minutes() {
        assertEquals("1 day before", reminderLabel(ReminderRule.BeforeDeadline("a", 1_440)))
        assertEquals("2 days before", reminderLabel(ReminderRule.BeforeDeadline("b", 2_880)))
        assertEquals("90 minutes before", reminderLabel(ReminderRule.BeforeDeadline("c", 90)))
    }
}