package com.itera.app.domain.model

import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ActivityDraftValidationTest {

    private val lima = ZoneId.of("America/Lima")
    private val exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline
    private val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

    private fun draft() = ActivityDraft(title = "Final project")

    @Test
    fun a_minimal_draft_is_valid() {
        assertNull(draft().validate())
    }

    @Test
    fun a_blank_title_is_rejected() {
        assertEquals(ActivityError.BLANK_TITLE, draft().copy(title = "   ").validate())
    }

    @Test
    fun a_title_that_is_too_long_is_rejected() {
        val long = "a".repeat(MAX_ACTIVITY_TITLE_LENGTH + 1)
        assertEquals(ActivityError.TITLE_TOO_LONG, draft().copy(title = long).validate())
    }

    @Test
    fun a_custom_type_label_that_is_too_long_is_rejected() {
        val result = draft().copy(
            type = ActivityType.OTHER,
            customTypeLabel = "a".repeat(MAX_CUSTOM_TYPE_LABEL_LENGTH + 1),
        ).validate()

        assertEquals(ActivityError.CUSTOM_LABEL_TOO_LONG, result)
    }

    @Test
    fun reminders_need_a_deadline() {
        val result = draft().copy(
            reminders = listOf(ReminderRule.BeforeDeadline("r1", 60)),
        ).validate()

        assertEquals(ActivityError.REMINDERS_NEED_DEADLINE, result)
    }

    @Test
    fun minutes_before_needs_an_exact_time() {
        val result = draft().copy(
            deadline = dateOnly,
            reminders = listOf(ReminderRule.BeforeDeadline("r1", 60)),
        ).validate()

        assertEquals(ActivityError.REMINDER_NEEDS_EXACT_TIME, result)
    }

    @Test
    fun the_day_before_reminder_works_with_only_a_date() {
        val result = draft().copy(
            deadline = dateOnly,
            reminders = listOf(ReminderRule.DayBeforeAt("r1", LocalTime.of(21, 0))),
        ).validate()

        assertNull(result)
    }

    @Test
    fun a_reminder_offset_outside_the_allowed_range_is_rejected() {
        val result = draft().copy(
            deadline = exact,
            reminders = listOf(ReminderRule.BeforeDeadline("r1", 0)),
        ).validate()

        assertEquals(ActivityError.INVALID_REMINDER, result)
    }
}