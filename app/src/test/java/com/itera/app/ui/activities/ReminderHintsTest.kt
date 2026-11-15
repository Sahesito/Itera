package com.itera.app.ui.activities

import com.itera.app.domain.model.ReminderRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderHintsTest {

    private val lima = ZoneId.of("America/Lima")

    // 28 Oct 2026, 23:59 in Lima = 29 Oct 04:59 UTC
    private fun state(vararg rules: ReminderRule) = ActivityEditorState(
        zone = lima,
        title = "Essay",
        deadlineMode = DeadlineMode.EXACT,
        date = LocalDate.of(2026, 10, 28),
        time = LocalTime.of(23, 59),
        reminders = rules.toList(),
    )

    @Test
    fun there_is_nothing_to_report_without_reminders() {
        assertTrue(state().skippedReminders(Instant.parse("2026-10-29T05:00:00Z"), lima).isEmpty())
    }

    @Test
    fun a_minutes_before_reminder_in_the_past_is_reported() {
        val rule = ReminderRule.BeforeDeadline("r1", 60) // fires at 03:59 UTC

        val late = state(rule).skippedReminders(Instant.parse("2026-10-29T04:00:00Z"), lima)
        val early = state(rule).skippedReminders(Instant.parse("2026-10-29T03:00:00Z"), lima)

        assertEquals(listOf(rule), late)
        assertTrue(early.isEmpty())
    }

    @Test
    fun a_day_before_reminder_in_the_past_is_reported() {
        val rule = ReminderRule.DayBeforeAt("r1", LocalTime.of(21, 0)) // fires 28 Oct 02:00 UTC

        val skipped = state(rule).skippedReminders(Instant.parse("2026-10-28T03:00:00Z"), lima)

        assertEquals(listOf(rule), skipped)
    }

    @Test
    fun an_incomplete_deadline_reports_nothing_instead_of_failing() {
        val incomplete = state(ReminderRule.BeforeDeadline("r1", 60)).copy(time = null)

        assertTrue(incomplete.skippedReminders(Instant.parse("2026-10-29T05:00:00Z"), lima).isEmpty())
    }

    @Test
    fun labels_read_naturally_inside_a_sentence() {
        assertEquals("1 hour before", reminderLabel(ReminderRule.BeforeDeadline("a", 60)))
        assertEquals("2 hours before", reminderLabel(ReminderRule.BeforeDeadline("b", 120)))
        assertEquals("30 minutes before", reminderLabel(ReminderRule.BeforeDeadline("c", 30)))
        assertTrue(reminderLabel(ReminderRule.DayBeforeAt("d", LocalTime.of(21, 0))).startsWith("day before at"))
    }
}