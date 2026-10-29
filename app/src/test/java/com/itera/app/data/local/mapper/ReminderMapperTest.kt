package com.itera.app.data.local.mapper

import com.itera.app.data.local.entity.ReminderEntity
import com.itera.app.domain.model.ReminderKind
import com.itera.app.domain.model.ReminderRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalTime

class ReminderMapperTest {

    @Test
    fun a_before_deadline_rule_round_trips() {
        val rule = ReminderRule.BeforeDeadline("r1", minutes = 90)

        val entity = rule.toEntity("a1")

        assertEquals(ReminderKind.BEFORE_DEADLINE, entity.kind)
        assertEquals(90, entity.offsetMinutes)
        assertEquals(rule, entity.toRule())
    }

    @Test
    fun a_day_before_rule_is_stored_as_minutes_after_midnight() {
        val rule = ReminderRule.DayBeforeAt("r1", LocalTime.of(21, 0))

        val entity = rule.toEntity("a1")

        assertEquals(1260, entity.timeOfDayMinutes)
        assertEquals(rule, entity.toRule())
    }

    @Test
    fun an_inconsistent_reminder_row_fails_with_a_clear_error() {
        val broken = ReminderEntity("r1", "a1", ReminderKind.BEFORE_DEADLINE, offsetMinutes = null)

        assertThrows(IllegalStateException::class.java) { broken.toRule() }
    }
}