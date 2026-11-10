package com.itera.app.ui.today

import com.itera.app.domain.model.ActivitySummary
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.time.DefaultWarningWindow
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import com.itera.app.ui.activities.ActivityRow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class AgendaGroupingTest {

    private val lima = ZoneId.of("America/Lima")

    // 29 Oct 2026, 10:00 in Lima
    private val now = Instant.parse("2026-10-29T15:00:00Z")

    private fun exact(month: Int, day: Int, hour: Int = 23, minute: Int = 59): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, month, day, hour, minute), lima).deadline

    private fun row(id: String, deadline: Deadline, completed: Boolean = false) = ActivityRow(
        activity = ActivitySummary(
            id = id,
            subjectId = null,
            type = ActivityType.TASK,
            customTypeLabel = null,
            title = "Title $id",
            priority = Priority.MEDIUM,
            isCompleted = completed,
            deadline = deadline,
        ),
        subject = null,
    )

    private fun sectionsOf(vararg rows: ActivityRow): Map<AgendaSection, List<String>> =
        groupAgenda(rows.toList(), now, lima, DefaultWarningWindow)
            .associate { group -> group.section to group.rows.map { it.activity.id } }

    @Test
    fun splits_activities_into_sections() {
        val sections = sectionsOf(
            row("overdue", exact(10, 28)),
            row("today", exact(10, 29)),
            row("week", exact(10, 31)),
            row("later", exact(11, 20)),
            row("none", Deadline.None),
            row("done", exact(10, 20), completed = true),
        )

        assertEquals(listOf("overdue"), sections[AgendaSection.Overdue])
        assertEquals(listOf("today"), sections[AgendaSection.Today])
        assertEquals(listOf("week"), sections[AgendaSection.ThisWeek])
        assertEquals(listOf("later"), sections[AgendaSection.Later])
        assertEquals(listOf("none"), sections[AgendaSection.NoDeadline])
        assertEquals(listOf("done"), sections[AgendaSection.Completed])
    }

    @Test
    fun the_seven_day_window_ends_after_the_seventh_day() {
        val sections = sectionsOf(
            row("day7", exact(11, 5)),
            row("day8", exact(11, 6)),
        )

        assertEquals(listOf("day7"), sections[AgendaSection.ThisWeek])
        assertEquals(listOf("day8"), sections[AgendaSection.Later])
    }

    @Test
    fun a_completed_activity_never_shows_as_overdue() {
        val sections = sectionsOf(row("done", exact(10, 1), completed = true))

        assertEquals(listOf(AgendaSection.Completed), sections.keys.toList())
    }

    @Test
    fun a_date_only_deadline_today_is_not_overdue_until_the_day_ends() {
        val sections = sectionsOf(
            row("dateToday", Deadline.DateOnly(LocalDate.of(2026, 10, 29), lima)),
            row("dateYesterday", Deadline.DateOnly(LocalDate.of(2026, 10, 28), lima)),
        )

        assertEquals(listOf("dateToday"), sections[AgendaSection.Today])
        assertEquals(listOf("dateYesterday"), sections[AgendaSection.Overdue])
    }

    @Test
    fun keeps_the_incoming_order_and_omits_empty_sections() {
        val groups = groupAgenda(
            listOf(row("a", exact(10, 29, 14, 0)), row("b", exact(10, 29, 18, 0))),
            now,
            lima,
            DefaultWarningWindow,
        )

        assertEquals(1, groups.size)
        assertEquals(AgendaSection.Today, groups.single().section)
        assertEquals(listOf("a", "b"), groups.single().rows.map { it.activity.id })
    }

    @Test
    fun counts_how_many_of_todays_activities_are_done() {
        val progress = todayProgress(
            listOf(
                row("a", exact(10, 29), completed = true),
                row("b", exact(10, 29)),
                row("c", exact(10, 30)),
            ),
            now,
            lima,
        )

        assertEquals(TodayProgress(done = 1, total = 2), progress)
        assertEquals(0.5f, progress.fraction, 0.0001f)
    }

    @Test
    fun the_progress_is_empty_when_nothing_is_due_today() {
        val progress = todayProgress(listOf(row("c", exact(10, 30))), now, lima)

        assertEquals(TodayProgress(0, 0), progress)
        assertEquals(0f, progress.fraction, 0.0001f)
    }
}