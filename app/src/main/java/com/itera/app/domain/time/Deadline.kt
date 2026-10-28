package com.itera.app.domain.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

sealed interface Deadline {
    /** No deadline at all. */
    data object None : Deadline

    /** The day is known but the time is not. Valid until the end of [date] in [zone]. */
    data class DateOnly(val date: LocalDate, val zone: ZoneId) : Deadline

    /** An exact moment. [zone] is the reference zone the user picked it in. */
    data class Exact(val instant: Instant, val zone: ZoneId) : Deadline
}

/**
 * The moment from which the activity counts as overdue, or null when there is no deadline.
 * For [Deadline.DateOnly] it is the start of the following day, never midnight of the same day.
 */
fun Deadline.effectiveInstant(): Instant? = when (this) {
    Deadline.None -> null
    is Deadline.DateOnly -> date.plusDays(1).atStartOfDay(zone).toInstant()
    is Deadline.Exact -> instant
}

enum class LocalTimeAdjustment {
    None,
    ShiftedForwardForGap,
    AmbiguousUsedEarlierOffset,
}

data class ResolvedDeadline(
    val deadline: Deadline.Exact,
    val adjustment: LocalTimeAdjustment,
)

/**
 * Converts a local date and time picked by the user into an exact deadline.
 * A time skipped by a clock change moves to the next valid time; an ambiguous
 * time uses its first occurrence. [ResolvedDeadline.adjustment] reports which case happened.
 */
fun resolveLocalDeadline(local: LocalDateTime, zone: ZoneId): ResolvedDeadline {
    val adjustment = when (zone.rules.getValidOffsets(local).size) {
        0 -> LocalTimeAdjustment.ShiftedForwardForGap
        2 -> LocalTimeAdjustment.AmbiguousUsedEarlierOffset
        else -> LocalTimeAdjustment.None
    }
    val zoned = ZonedDateTime.ofLocal(local, zone, null)
    return ResolvedDeadline(Deadline.Exact(zoned.toInstant(), zone), adjustment)
}

/** The deadline as the user picked it, in its reference zone. */
fun Deadline.Exact.localDateTime(): LocalDateTime = LocalDateTime.ofInstant(instant, zone)

/** Changes only the day, keeping the time of day exactly as it was. */
fun Deadline.Exact.withLocalDate(date: LocalDate): ResolvedDeadline =
    resolveLocalDeadline(localDateTime().with(date), zone)

/** Changes only the time, keeping the day and the selected minutes untouched. */
fun Deadline.Exact.withLocalTime(time: LocalTime): ResolvedDeadline =
    resolveLocalDeadline(localDateTime().with(time), zone)

/**
 * Chronological order: earliest first, no deadline last. Within a day, exact times come
 * first and a date-only deadline goes after them, so no time is ever invented.
 */
val DeadlineChronologicalComparator: Comparator<Deadline> =
    compareBy<Deadline, Instant?>(nullsLast<Instant>()) { it.effectiveInstant() }