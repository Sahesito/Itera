package com.itera.app.domain.reminders

import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderRelevanceTest {

    private val lima = ZoneId.of("America/Lima")

    // 28 Oct 2026, 23:59 in Lima
    private val deadline: Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline

    private val beforeDeadline = deadline.instant.minusSeconds(3_600)

    private fun activity(
        deadline: Deadline = this.deadline,
        completed: Boolean = false,
        rules: List<ReminderRule> = listOf(ReminderRule.BeforeDeadline("r1", 60)),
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

    @Test
    fun a_pending_activity_with_an_active_rule_and_a_future_deadline_is_relevant() {
        assertTrue(isReminderRelevant(activity(), "r1", beforeDeadline))
    }

    @Test
    fun a_completed_or_deleted_activity_is_not_relevant() {
        assertFalse(isReminderRelevant(activity(completed = true), "r1", beforeDeadline))
        assertFalse(isReminderRelevant(null, "r1", beforeDeadline))
    }

    @Test
    fun a_removed_or_disabled_rule_is_not_relevant() {
        assertFalse(isReminderRelevant(activity(), "other", beforeDeadline))
        val disabled = activity(rules = listOf(ReminderRule.BeforeDeadline("r1", 60, isEnabled = false)))
        assertFalse(isReminderRelevant(disabled, "r1", beforeDeadline))
    }

    @Test
    fun a_reminder_after_the_deadline_is_not_relevant() {
        assertFalse(isReminderRelevant(activity(), "r1", deadline.instant))
        assertFalse(isReminderRelevant(activity(), "r1", deadline.instant.plusSeconds(60)))
    }

    @Test
    fun an_activity_without_deadline_is_not_relevant() {
        assertFalse(isReminderRelevant(activity(deadline = Deadline.None), "r1", beforeDeadline))
    }
}