package com.itera.app.domain.reminders

import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ReminderPlannerTest {

    private val lima = ZoneId.of("America/Lima")
    private val tokyo = ZoneId.of("Asia/Tokyo")
    private val newYork = ZoneId.of("America/New_York")

    // 28 Oct 2026, 23:59 in Lima = 29 Oct 04:59 UTC
    private val deadline: Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline

    private val farBefore = Instant.parse("2026-10-20T12:00:00Z")

    private fun activity(
        deadline: Deadline,
        rules: List<ReminderRule>,
        completed: Boolean = false,
    ) = Activity(
        id = "a1",
        subjectId = null,
        type = ActivityType.TASK,
        customTypeLabel = null,
        title = "Essay",
        description = "",
        notes = "",
        priority = Priority.MEDIUM,
        isCompleted = completed,
        completedAt = null,
        deadline = deadline,
        subtasks = emptyList(),
        reminders = rules,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private fun before(id: String, minutes: Int, enabled: Boolean = true) =
        ReminderRule.BeforeDeadline(id, minutes, enabled)

    private fun dayBefore(id: String, time: LocalTime = LocalTime.of(21, 0)) =
        ReminderRule.DayBeforeAt(id, time)

    @Test
    fun before_deadline_fires_the_given_minutes_before_an_exact_deadline() {
        val plan = planReminders(activity(deadline, listOf(before("r1", 60))), farBefore, lima)

        assertEquals(
            listOf(PlannedReminder("r1", "a1", Instant.parse("2026-10-29T03:59:00Z"))),
            plan.scheduled,
        )
    }

    @Test
    fun day_before_fires_at_the_chosen_time_on_the_previous_day() {
        val plan = planReminders(activity(deadline, listOf(dayBefore("r1"))), farBefore, lima)

        // 27 Oct 21:00 in Lima
        assertEquals(Instant.parse("2026-10-28T02:00:00Z"), plan.scheduled.single().triggerAt)
    }

    @Test
    fun day_before_works_with_a_date_only_deadline() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        val plan = planReminders(activity(dateOnly, listOf(dayBefore("r1"))), farBefore, lima)

        // 29 Oct 21:00 in Lima
        assertEquals(Instant.parse("2026-10-30T02:00:00Z"), plan.scheduled.single().triggerAt)
    }

    @Test
    fun minutes_before_is_ignored_when_there_is_no_exact_time() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        val plan = planReminders(activity(dateOnly, listOf(before("r1", 60))), farBefore, lima)

        assertTrue(plan.scheduled.isEmpty())
        assertTrue(plan.skipped.isEmpty())
    }

    @Test
    fun past_reminders_are_skipped_and_future_ones_are_scheduled() {
        val now = Instant.parse("2026-10-28T12:00:00Z")
        val rules = listOf(before("future", 60), dayBefore("past"))

        val plan = planReminders(activity(deadline, rules), now, lima)

        assertEquals(listOf("future"), plan.scheduled.map { it.reminderId })
        assertEquals(listOf("past"), plan.skipped.map { it.reminderId })
        assertEquals(deadline.instant, plan.skipped.single().deadlineAt)
    }

    @Test
    fun a_reminder_exactly_at_the_current_time_counts_as_past() {
        val now = deadline.instant.minus(Duration.ofMinutes(60))

        val plan = planReminders(activity(deadline, listOf(before("r1", 60))), now, lima)

        assertTrue(plan.scheduled.isEmpty())
        assertEquals(listOf("r1"), plan.skipped.map { it.reminderId })
    }

    @Test
    fun a_completed_activity_plans_nothing() {
        val plan = planReminders(
            activity(deadline, listOf(before("r1", 60)), completed = true),
            farBefore,
            lima,
        )

        assertEquals(ReminderPlan(), plan)
    }

    @Test
    fun an_activity_without_deadline_plans_nothing() {
        val plan = planReminders(activity(Deadline.None, listOf(dayBefore("r1"))), farBefore, lima)

        assertEquals(ReminderPlan(), plan)
    }

    @Test
    fun disabled_rules_are_ignored() {
        val plan = planReminders(
            activity(deadline, listOf(before("r1", 60, enabled = false))),
            farBefore,
            lima,
        )

        assertEquals(ReminderPlan(), plan)
    }

    @Test
    fun moving_the_deadline_moves_every_trigger() {
        val rules = listOf(before("r1", 60), dayBefore("r2"))
        val moved = resolveLocalDeadline(LocalDateTime.of(2026, 10, 30, 8, 30), lima).deadline

        val first = planReminders(activity(deadline, rules), farBefore, lima)
        val second = planReminders(activity(moved, rules), farBefore, lima)

        assertEquals(
            Instant.parse("2026-10-30T12:30:00Z"),
            second.scheduled.single { it.reminderId == "r1" }.triggerAt,
        )
        assertTrue(first.scheduled.map { it.triggerAt } != second.scheduled.map { it.triggerAt })
    }

    @Test
    fun the_day_before_follows_the_device_zone() {
        val rules = listOf(dayBefore("r1"))

        val inLima = planReminders(activity(deadline, rules), farBefore, lima)
        val inTokyo = planReminders(activity(deadline, rules), farBefore, tokyo)

        // Same deadline: 28 Oct 23:59 in Lima is 29 Oct 13:59 in Tokyo.
        assertEquals(Instant.parse("2026-10-28T02:00:00Z"), inLima.scheduled.single().triggerAt)
        assertEquals(Instant.parse("2026-10-28T12:00:00Z"), inTokyo.scheduled.single().triggerAt)
    }

    @Test
    fun a_time_skipped_by_a_clock_change_moves_forward() {
        // New York, 8 March 2026: 02:30 does not exist; the deadline is the day after.
        val marchDeadline =
            resolveLocalDeadline(LocalDateTime.of(2026, 3, 9, 23, 59), newYork).deadline
        val rules = listOf(dayBefore("r1", LocalTime.of(2, 30)))

        val plan = planReminders(
            activity(marchDeadline, rules),
            Instant.parse("2026-03-01T12:00:00Z"),
            newYork,
        )

        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), plan.scheduled.single().triggerAt)
    }

    @Test
    fun scheduled_reminders_are_sorted_by_trigger_time() {
        val rules = listOf(before("late", 30), before("early", 120))

        val plan = planReminders(activity(deadline, rules), farBefore, lima)

        assertEquals(listOf("early", "late"), plan.scheduled.map { it.reminderId })
        assertNull(plan.skipped.firstOrNull())
    }
}