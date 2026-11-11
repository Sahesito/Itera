package com.itera.app.domain.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ReminderReconciliationTest {

    private val now = Instant.parse("2026-10-28T12:00:00Z")
    private val in1h = now.plus(Duration.ofHours(1))
    private val in2h = now.plus(Duration.ofHours(2))
    private val ago1h = now.minus(Duration.ofHours(1))

    private fun planned(id: String, at: Instant) = PlannedReminder(id, "a1", at)
    private fun armed(id: String, at: Instant) = ArmedReminder(id, "a1", at)

    private fun skipped(id: String, at: Instant, deadlineAt: Instant?) =
        SkippedReminder(id, "a1", at, deadlineAt)

    private fun apply(current: List<ArmedReminder>, diff: ReminderDiff): List<ArmedReminder> {
        val rearmed = diff.toSchedule.map { it.reminderId }.toSet()
        val gone = (diff.toCancel + diff.toDeliverNow).map { it.reminderId }.toSet()
        val kept = current.filter { it.reminderId !in rearmed && it.reminderId !in gone }
        return kept + diff.toSchedule.map { armed(it.reminderId, it.triggerAt) }
    }

    @Test
    fun everything_is_scheduled_when_nothing_is_armed() {
        val plan = ReminderPlan(scheduled = listOf(planned("r1", in1h), planned("r2", in2h)))

        val diff = diffReminders(plan, emptyList(), now)

        assertEquals(plan.scheduled, diff.toSchedule)
        assertTrue(diff.toCancel.isEmpty())
        assertTrue(diff.toDeliverNow.isEmpty())
    }

    @Test
    fun an_unchanged_plan_needs_no_work() {
        val plan = ReminderPlan(scheduled = listOf(planned("r1", in1h)))

        val diff = diffReminders(plan, listOf(armed("r1", in1h)), now)

        assertTrue(diff.isEmpty)
    }

    @Test
    fun a_changed_trigger_is_armed_again_and_not_cancelled() {
        val plan = ReminderPlan(scheduled = listOf(planned("r1", in2h)))

        val diff = diffReminders(plan, listOf(armed("r1", in1h)), now)

        assertEquals(listOf(planned("r1", in2h)), diff.toSchedule)
        assertTrue(diff.toCancel.isEmpty())
    }

    @Test
    fun a_removed_reminder_is_cancelled() {
        val diff = diffReminders(ReminderPlan(), listOf(armed("r1", in1h)), now)

        assertEquals(listOf(armed("r1", in1h)), diff.toCancel)
        assertTrue(diff.toSchedule.isEmpty())
    }

    @Test
    fun a_reminder_missed_while_the_app_was_not_running_is_delivered_late() {
        val plan = ReminderPlan(skipped = listOf(skipped("r1", ago1h, deadlineAt = in1h)))

        val diff = diffReminders(plan, listOf(armed("r1", ago1h)), now)

        assertEquals(listOf(armed("r1", ago1h)), diff.toDeliverNow)
        assertTrue(diff.toCancel.isEmpty())
    }

    @Test
    fun a_reminder_invalidated_by_an_edit_is_cancelled_not_delivered() {
        // The armed alarm was still in the future, but the new plan says that time has passed.
        val plan = ReminderPlan(skipped = listOf(skipped("r1", ago1h, deadlineAt = in1h)))

        val diff = diffReminders(plan, listOf(armed("r1", in1h)), now)

        assertEquals(listOf(armed("r1", in1h)), diff.toCancel)
        assertTrue(diff.toDeliverNow.isEmpty())
    }

    @Test
    fun a_missed_reminder_is_dropped_once_the_deadline_has_passed() {
        val plan = ReminderPlan(skipped = listOf(skipped("r1", ago1h, deadlineAt = ago1h)))

        val diff = diffReminders(plan, listOf(armed("r1", ago1h)), now)

        assertEquals(listOf(armed("r1", ago1h)), diff.toCancel)
        assertTrue(diff.toDeliverNow.isEmpty())
    }

    @Test
    fun applying_the_diff_twice_is_idempotent() {
        val plan = ReminderPlan(scheduled = listOf(planned("r1", in1h), planned("r2", in2h)))

        val first = diffReminders(plan, emptyList(), now)
        val afterFirst = apply(emptyList(), first)
        val second = diffReminders(plan, afterFirst, now)

        assertEquals(2, afterFirst.size)
        assertTrue(second.isEmpty)
    }
}