package com.itera.app.ui.calendar

import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.TemporalState
import com.itera.app.domain.time.calculateTemporalState
import com.itera.app.domain.time.effectiveInstant
import com.itera.app.ui.activities.ActivityRow
import com.itera.app.ui.activities.formatDateFull
import com.itera.app.ui.today.dueDate
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarMode { DAY, WEEK, MONTH }

/** Stands for "activities without a subject" inside [CalendarFilter.subjectIds]. */
const val NO_SUBJECT = "__none__"

/** An empty group means "everything". Inside a group the choice is "or"; between groups it is "and". */
data class CalendarFilter(
    val subjectIds: Set<String> = emptySet(),
    val types: Set<ActivityType> = emptySet(),
    val states: Set<TemporalState> = emptySet(),
) {
    val isActive: Boolean
        get() = subjectIds.isNotEmpty() || types.isNotEmpty() || states.isNotEmpty()

    fun toggleSubject(id: String) = copy(subjectIds = subjectIds.toggled(id))
    fun toggleType(type: ActivityType) = copy(types = types.toggled(type))
    fun toggleState(state: TemporalState) = copy(states = states.toggled(state))
}

private fun <T> Set<T>.toggled(item: T): Set<T> = if (item in this) this - item else this + item

fun List<ActivityRow>.applyFilter(
    criteria: CalendarFilter,
    now: Instant,
    warningWindow: Duration,
): List<ActivityRow> {
    if (!criteria.isActive) return this
    return filter { row ->
        val summary = row.activity
        val subjectMatches =
            criteria.subjectIds.isEmpty() || (summary.subjectId ?: NO_SUBJECT) in criteria.subjectIds
        val typeMatches = criteria.types.isEmpty() || summary.type in criteria.types
        val stateMatches = criteria.states.isEmpty() ||
                calculateTemporalState(now, summary.deadline, summary.isCompleted, warningWindow) in criteria.states
        subjectMatches && typeMatches && stateMatches
    }
}

/** Activities of one day: those with a time in chronological order, then those with only a date. */
data class DayAgenda(
    val timed: List<ActivityRow>,
    val untimed: List<ActivityRow>,
) {
    val all: List<ActivityRow> get() = timed + untimed
    val isEmpty: Boolean get() = timed.isEmpty() && untimed.isEmpty()
}

/** The day is decided in [zone], normally the device zone. */
fun agendaFor(date: LocalDate, rows: List<ActivityRow>, zone: ZoneId): DayAgenda {
    val sameDay = rows.filter { dueDate(it.activity.deadline, zone) == date }
    val timed = sameDay
        .filter { it.activity.deadline is Deadline.Exact }
        .sortedWith(
            compareBy<ActivityRow> { it.activity.deadline.effectiveInstant() }
                .thenBy { it.activity.title.lowercase() },
        )
    val untimed = sameDay
        .filter { it.activity.deadline is Deadline.DateOnly }
        .sortedBy { it.activity.title.lowercase() }
    return DayAgenda(timed, untimed)
}

data class DaySummary(
    val total: Int,
    val pending: Int,
    /** Up to three distinct subject color ids of pending activities; null means no subject. */
    val subjectColorIds: List<String?>,
    val pendingExams: Int,
) {
    val hasExamConflict: Boolean get() = pendingExams >= 2
}

private val ExamTypes = setOf(ActivityType.EXAM, ActivityType.QUIZ)

fun summarize(agenda: DayAgenda): DaySummary {
    val all = agenda.all
    val pendingRows = all.filter { !it.activity.isCompleted }
    return DaySummary(
        total = all.size,
        pending = pendingRows.size,
        subjectColorIds = pendingRows.map { it.subject?.colorId }.distinct().take(3),
        pendingExams = pendingRows.count { it.activity.type in ExamTypes },
    )
}

fun weekDays(date: LocalDate, firstDayOfWeek: DayOfWeek): List<LocalDate> {
    val start = date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    return List(7) { start.plusDays(it.toLong()) }
}

/** Full weeks covering the month, including the days of neighbouring months. */
fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate>> {
    val last = month.atEndOfMonth()
    var start = weekDays(month.atDay(1), firstDayOfWeek).first()
    val weeks = mutableListOf<List<LocalDate>>()
    while (!start.isAfter(last)) {
        val weekStart = start
        weeks += List(7) { weekStart.plusDays(it.toLong()) }
        start = start.plusDays(7)
    }
    return weeks
}

fun CalendarMode.step(date: LocalDate, direction: Int): LocalDate = when (this) {
    CalendarMode.DAY -> date.plusDays(direction.toLong())
    CalendarMode.WEEK -> date.plusWeeks(direction.toLong())
    CalendarMode.MONTH -> date.plusMonths(direction.toLong())
}

fun calendarTitle(
    mode: CalendarMode,
    date: LocalDate,
    firstDayOfWeek: DayOfWeek,
    locale: Locale = Locale.getDefault(),
): String = when (mode) {
    CalendarMode.DAY -> formatDateFull(date, locale)
    CalendarMode.WEEK -> {
        val days = weekDays(date, firstDayOfWeek)
        val short = DateTimeFormatter.ofPattern("MMM d", locale)
        val withYear = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
        val start = days.first()
        val end = days.last()
        if (start.year == end.year) {
            "${short.format(start)} – ${withYear.format(end)}"
        } else {
            "${withYear.format(start)} – ${withYear.format(end)}"
        }
    }
    CalendarMode.MONTH -> DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(date)
}

/** What the calendar screen is showing; the data itself comes from the activities. */
data class CalendarUiState(
    val selectedDate: LocalDate,
    val mode: CalendarMode = CalendarMode.MONTH,
    val filter: CalendarFilter = CalendarFilter(),
)

fun CalendarUiState.stepped(direction: Int): CalendarUiState =
    copy(selectedDate = mode.step(selectedDate, direction))