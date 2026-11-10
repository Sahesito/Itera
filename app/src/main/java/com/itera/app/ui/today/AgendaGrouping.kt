package com.itera.app.ui.today

import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.TemporalState
import com.itera.app.domain.time.calculateTemporalState
import com.itera.app.ui.activities.ActivityRow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class AgendaSection { Overdue, Today, ThisWeek, Later, NoDeadline, Completed }

data class AgendaGroup(val section: AgendaSection, val rows: List<ActivityRow>)

data class TodayProgress(val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

internal fun dueDate(deadline: Deadline, zone: ZoneId): LocalDate? = when (deadline) {
    Deadline.None -> null
    is Deadline.DateOnly -> deadline.date
    is Deadline.Exact -> deadline.instant.atZone(zone).toLocalDate()
}

/**
 * Splits the activities into agenda sections, keeping the incoming (chronological) order
 * inside each one. Empty sections are left out.
 */
fun groupAgenda(
    rows: List<ActivityRow>,
    now: Instant,
    zone: ZoneId,
    warningWindow: Duration,
): List<AgendaGroup> {
    val today = now.atZone(zone).toLocalDate()

    fun sectionOf(row: ActivityRow): AgendaSection {
        val summary = row.activity
        return when (calculateTemporalState(now, summary.deadline, summary.isCompleted, warningWindow)) {
            TemporalState.Completed -> AgendaSection.Completed
            TemporalState.NoDeadline -> AgendaSection.NoDeadline
            TemporalState.Overdue -> AgendaSection.Overdue
            TemporalState.Upcoming, TemporalState.DueSoon -> {
                val date = checkNotNull(dueDate(summary.deadline, zone))
                when {
                    date <= today -> AgendaSection.Today
                    date <= today.plusDays(7) -> AgendaSection.ThisWeek
                    else -> AgendaSection.Later
                }
            }
        }
    }

    val bySection = rows.groupBy { sectionOf(it) }
    return AgendaSection.entries.mapNotNull { section ->
        bySection[section]?.let { AgendaGroup(section, it) }
    }
}

/** How many of the activities due today are already done. */
fun todayProgress(rows: List<ActivityRow>, now: Instant, zone: ZoneId): TodayProgress {
    val today = now.atZone(zone).toLocalDate()
    val dueToday = rows.filter { dueDate(it.activity.deadline, zone) == today }
    return TodayProgress(
        done = dueToday.count { it.activity.isCompleted },
        total = dueToday.size,
    )
}