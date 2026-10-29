package com.itera.app.ui.activities

import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.LocalTimeAdjustment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ActivityEditorStateTest {

    private val lima = ZoneId.of("America/Lima")
    private val newYork = ZoneId.of("America/New_York")

    private fun state(zone: ZoneId = lima) = ActivityEditorState(zone = zone, title = "Essay")

    private fun ready(state: ActivityEditorState) =
        (state.toDraft() as DraftBuild.Ready).draft

    private fun activityWith(deadline: Deadline, zone: ZoneId = lima) = Activity(
        id = "a1",
        subjectId = null,
        type = ActivityType.TASK,
        customTypeLabel = null,
        title = "Essay",
        description = "",
        notes = "",
        priority = Priority.MEDIUM,
        isCompleted = false,
        completedAt = null,
        deadline = deadline,
        subtasks = emptyList(),
        reminders = emptyList(),
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    @Test
    fun no_deadline_builds_a_draft_without_deadline_and_drops_reminders() {
        val withReminder = state().copy(
            reminders = listOf(ReminderRule.BeforeDeadline("r1", 60)),
        )

        val draft = ready(withReminder)

        assertEquals(Deadline.None, draft.deadline)
        assertTrue(draft.reminders.isEmpty())
    }

    @Test
    fun date_only_needs_a_date_and_keeps_only_day_before_reminders() {
        val incomplete = state().copy(deadlineMode = DeadlineMode.DATE_ONLY)
        assertEquals(DraftBuild.DeadlineIncomplete, incomplete.toDraft())

        val complete = incomplete.copy(
            date = LocalDate.of(2026, 10, 30),
            reminders = listOf(
                ReminderRule.BeforeDeadline("r1", 60),
                ReminderRule.DayBeforeAt("r2", LocalTime.of(21, 0)),
            ),
        )
        val draft = ready(complete)

        assertEquals(Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima), draft.deadline)
        assertEquals(listOf("r2"), draft.reminders.map { it.id })
    }

    @Test
    fun an_exact_deadline_needs_both_the_date_and_the_time() {
        val onlyDate = state().copy(
            deadlineMode = DeadlineMode.EXACT,
            date = LocalDate.of(2026, 10, 28),
        )

        assertEquals(DraftBuild.DeadlineIncomplete, onlyDate.toDraft())
    }

    @Test
    fun an_exact_deadline_is_resolved_in_its_reference_zone() {
        val complete = state().copy(
            deadlineMode = DeadlineMode.EXACT,
            date = LocalDate.of(2026, 10, 28),
            time = LocalTime.of(23, 59),
        )

        val deadline = ready(complete).deadline as Deadline.Exact

        assertEquals(Instant.parse("2026-10-29T04:59:00Z"), deadline.instant)
        assertEquals(lima, deadline.zone)
    }

    @Test
    fun an_untouched_deadline_keeps_its_stored_instant_even_for_a_repeated_time() {
        // New York, 1 Nov 2026: 01:30 happens twice. This is the second one, in standard time.
        val secondOccurrence = Deadline.Exact(Instant.parse("2026-11-01T06:30:00Z"), newYork)
        val opened = activityWith(secondOccurrence).toEditorState(deviceZone = lima)

        val draft = ready(opened)

        assertEquals(secondOccurrence, draft.deadline)
    }

    @Test
    fun opening_an_exact_deadline_shows_its_local_date_and_time_and_zone() {
        val exact = Deadline.Exact(Instant.parse("2026-10-29T04:59:00Z"), lima)

        val opened = activityWith(exact).toEditorState(deviceZone = newYork)

        assertEquals(DeadlineMode.EXACT, opened.deadlineMode)
        assertEquals(LocalDate.of(2026, 10, 28), opened.date)
        assertEquals(LocalTime.of(23, 59), opened.time)
        assertEquals(lima, opened.zone)
    }

    @Test
    fun a_time_skipped_by_a_clock_change_is_reported() {
        val skipped = state(newYork).copy(
            deadlineMode = DeadlineMode.EXACT,
            date = LocalDate.of(2026, 3, 8),
            time = LocalTime.of(2, 30),
        )

        assertEquals(LocalTimeAdjustment.ShiftedForwardForGap, skipped.timeAdjustment())
    }

    @Test
    fun toggling_a_preset_adds_and_removes_its_rule() {
        val on = emptyList<ReminderRule>().togglePreset(ReminderPreset.ONE_HOUR)
        assertEquals(1, on.size)
        assertTrue(ReminderPreset.ONE_HOUR.matches(on.single()))

        val off = on.togglePreset(ReminderPreset.ONE_HOUR)
        assertTrue(off.isEmpty())
    }

    @Test
    fun date_only_deadlines_only_offer_the_day_before_preset() {
        assertEquals(listOf(ReminderPreset.DAY_BEFORE), presetsFor(DeadlineMode.DATE_ONLY))
        assertTrue(presetsFor(DeadlineMode.NONE).isEmpty())
        assertEquals(ReminderPreset.entries, presetsFor(DeadlineMode.EXACT))
    }
}