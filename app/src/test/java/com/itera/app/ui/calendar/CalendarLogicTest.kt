package com.itera.app.ui.calendar

import com.itera.app.domain.model.ActivitySummary
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.Subject
import com.itera.app.domain.time.DefaultWarningWindow
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.TemporalState
import com.itera.app.domain.time.resolveLocalDeadline
import com.itera.app.ui.activities.ActivityRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

class CalendarLogicTest {

    private val lima = ZoneId.of("America/Lima")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    // 29 Oct 2026, 10:00 in Lima
    private val now = Instant.parse("2026-10-29T15:00:00Z")

    private val math = Subject("math", "Calculus", "blue", false)
    private val physics = Subject("phys", "Physics", "teal", false)

    private fun exact(month: Int, day: Int, hour: Int = 23, minute: Int = 59): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, month, day, hour, minute), lima).deadline

    private fun row(
        id: String,
        deadline: Deadline,
        subject: Subject? = null,
        type: ActivityType = ActivityType.TASK,
        completed: Boolean = false,
    ) = ActivityRow(
        activity = ActivitySummary(
            id = id,
            subjectId = subject?.id,
            type = type,
            customTypeLabel = null,
            title = id,
            priority = Priority.MEDIUM,
            isCompleted = completed,
            deadline = deadline,
        ),
        subject = subject,
    )

    private fun ids(rows: List<ActivityRow>) = rows.map { it.activity.id }

    // ---- Filters ----

    @Test
    fun without_criteria_everything_is_returned() {
        val rows = listOf(row("a", exact(10, 30)), row("b", Deadline.None))

        assertEquals(rows, rows.applyFilter(CalendarFilter(), now, DefaultWarningWindow))
    }

    @Test
    fun filters_by_subject_including_activities_without_one() {
        val rows = listOf(
            row("a", exact(10, 30), math),
            row("b", exact(10, 30), physics),
            row("c", exact(10, 30)),
        )

        val onlyMath = rows.applyFilter(CalendarFilter(subjectIds = setOf("math")), now, DefaultWarningWindow)
        val noSubject = rows.applyFilter(CalendarFilter(subjectIds = setOf(NO_SUBJECT)), now, DefaultWarningWindow)
        val mathOrNone = rows.applyFilter(
            CalendarFilter(subjectIds = setOf("math", NO_SUBJECT)),
            now,
            DefaultWarningWindow,
        )

        assertEquals(listOf("a"), ids(onlyMath))
        assertEquals(listOf("c"), ids(noSubject))
        assertEquals(listOf("a", "c"), ids(mathOrNone))
    }

    @Test
    fun filters_by_type() {
        val rows = listOf(
            row("a", exact(10, 30), type = ActivityType.EXAM),
            row("b", exact(10, 30), type = ActivityType.TASK),
        )

        val result = rows.applyFilter(CalendarFilter(types = setOf(ActivityType.EXAM)), now, DefaultWarningWindow)

        assertEquals(listOf("a"), ids(result))
    }

    @Test
    fun filters_by_temporal_state() {
        val rows = listOf(
            row("overdue", exact(10, 28)),
            row("upcoming", exact(10, 31)),
            row("done", exact(10, 28), completed = true),
        )

        val overdue = rows.applyFilter(
            CalendarFilter(states = setOf(TemporalState.Overdue)),
            now,
            DefaultWarningWindow,
        )
        val completed = rows.applyFilter(
            CalendarFilter(states = setOf(TemporalState.Completed)),
            now,
            DefaultWarningWindow,
        )

        assertEquals(listOf("overdue"), ids(overdue))
        assertEquals(listOf("done"), ids(completed))
    }

    @Test
    fun groups_combine_with_and_between_them() {
        val rows = listOf(
            row("a", exact(10, 30), math, ActivityType.EXAM),
            row("b", exact(10, 30), math, ActivityType.TASK),
            row("c", exact(10, 30), physics, ActivityType.EXAM),
        )

        val result = rows.applyFilter(
            CalendarFilter(subjectIds = setOf("math"), types = setOf(ActivityType.EXAM)),
            now,
            DefaultWarningWindow,
        )

        assertEquals(listOf("a"), ids(result))
    }

    // ---- Agenda of a day ----

    @Test
    fun a_day_lists_timed_activities_in_order_and_date_only_ones_after() {
        val rows = listOf(
            row("late", exact(10, 30, 23, 59)),
            row("dateOnly", Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)),
            row("early", exact(10, 30, 8, 30)),
            row("otherDay", exact(10, 31)),
        )

        val agenda = agendaFor(LocalDate.of(2026, 10, 30), rows, lima)

        assertEquals(listOf("early", "late"), ids(agenda.timed))
        assertEquals(listOf("dateOnly"), ids(agenda.untimed))
    }

    @Test
    fun the_device_zone_decides_which_day_an_exact_deadline_falls_on() {
        // 28 Oct 23:30 in Lima is 29 Oct 13:30 in Tokyo.
        val late = Deadline.Exact(Instant.parse("2026-10-29T04:30:00Z"), lima)
        val rows = listOf(row("a", late))

        assertEquals(listOf("a"), ids(agendaFor(LocalDate.of(2026, 10, 28), rows, lima).all))
        assertTrue(agendaFor(LocalDate.of(2026, 10, 28), rows, tokyo).isEmpty)
        assertEquals(listOf("a"), ids(agendaFor(LocalDate.of(2026, 10, 29), rows, tokyo).all))
    }

    @Test
    fun deadlines_around_midnight_fall_on_different_days() {
        val rows = listOf(
            row("a", exact(10, 28, 23, 59)),
            row("b", exact(10, 29, 0, 0)),
        )

        assertEquals(listOf("a"), ids(agendaFor(LocalDate.of(2026, 10, 28), rows, lima).all))
        assertEquals(listOf("b"), ids(agendaFor(LocalDate.of(2026, 10, 29), rows, lima).all))
    }

    @Test
    fun the_summary_counts_pending_ones_picks_colors_and_flags_exam_conflicts() {
        val agenda = DayAgenda(
            timed = listOf(
                row("exam", exact(10, 30), math, ActivityType.EXAM),
                row("quiz", exact(10, 30), physics, ActivityType.QUIZ),
                row("done", exact(10, 30), math, completed = true),
                row("plain", exact(10, 30)),
            ),
            untimed = emptyList(),
        )

        val summary = summarize(agenda)

        assertEquals(4, summary.total)
        assertEquals(3, summary.pending)
        assertEquals(listOf("blue", "teal", null), summary.subjectColorIds)
        assertEquals(2, summary.pendingExams)
        assertTrue(summary.hasExamConflict)
    }

    @Test
    fun one_exam_alone_is_not_a_conflict() {
        val agenda = DayAgenda(
            timed = listOf(row("exam", exact(10, 30), math, ActivityType.EXAM)),
            untimed = emptyList(),
        )

        assertFalse(summarize(agenda).hasExamConflict)
    }

    // ---- Weeks and months ----

    @Test
    fun week_days_follow_the_first_day_of_the_week() {
        val thursday = LocalDate.of(2026, 10, 29)

        val mondayStart = weekDays(thursday, DayOfWeek.MONDAY)
        val sundayStart = weekDays(thursday, DayOfWeek.SUNDAY)

        assertEquals(LocalDate.of(2026, 10, 26), mondayStart.first())
        assertEquals(LocalDate.of(2026, 11, 1), mondayStart.last())
        assertEquals(LocalDate.of(2026, 10, 25), sundayStart.first())
        assertEquals(LocalDate.of(2026, 10, 31), sundayStart.last())
    }

    @Test
    fun the_month_grid_covers_the_month_in_full_weeks() {
        val grid = monthGrid(YearMonth.of(2026, 10), DayOfWeek.MONDAY)

        assertEquals(5, grid.size)
        assertTrue(grid.all { it.size == 7 })
        assertEquals(LocalDate.of(2026, 9, 28), grid.first().first())
        assertEquals(LocalDate.of(2026, 11, 1), grid.last().last())
    }

    @Test
    fun a_month_can_need_six_weeks() {
        val grid = monthGrid(YearMonth.of(2026, 8), DayOfWeek.MONDAY)

        assertEquals(6, grid.size)
        assertEquals(LocalDate.of(2026, 7, 27), grid.first().first())
        assertEquals(LocalDate.of(2026, 9, 6), grid.last().last())
    }

    @Test
    fun stepping_moves_by_a_day_a_week_or_a_month() {
        val date = LocalDate.of(2026, 10, 29)

        assertEquals(LocalDate.of(2026, 10, 30), CalendarMode.DAY.step(date, 1))
        assertEquals(LocalDate.of(2026, 10, 22), CalendarMode.WEEK.step(date, -1))
        assertEquals(LocalDate.of(2026, 11, 29), CalendarMode.MONTH.step(date, 1))
        assertEquals(
            LocalDate.of(2027, 2, 28),
            CalendarMode.MONTH.step(LocalDate.of(2027, 1, 31), 1),
        )
    }

    @Test
    fun titles_describe_the_visible_period() {
        val date = LocalDate.of(2026, 10, 29)

        assertEquals("October 2026", calendarTitle(CalendarMode.MONTH, date, DayOfWeek.MONDAY, Locale.US))
        assertEquals("Oct 26 – Nov 1, 2026", calendarTitle(CalendarMode.WEEK, date, DayOfWeek.MONDAY, Locale.US))
        assertTrue(
            calendarTitle(CalendarMode.DAY, date, DayOfWeek.MONDAY, Locale.US)
                .contains("Thursday, October 29, 2026"),
        )
    }

    // ---- State ----

    @Test
    fun stepping_the_state_follows_the_current_mode() {
        val state = CalendarUiState(selectedDate = LocalDate.of(2026, 10, 29), mode = CalendarMode.WEEK)

        assertEquals(LocalDate.of(2026, 11, 5), state.stepped(1).selectedDate)
        assertEquals(CalendarMode.WEEK, state.stepped(1).mode)
    }

    @Test
    fun filters_toggle_on_and_off() {
        val on = CalendarFilter().toggleSubject("math").toggleType(ActivityType.EXAM)
        assertTrue(on.isActive)

        val off = on.toggleSubject("math").toggleType(ActivityType.EXAM)
        assertFalse(off.isActive)
    }
}