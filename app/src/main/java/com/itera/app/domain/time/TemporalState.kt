package com.itera.app.domain.time

import java.time.Duration
import java.time.Instant

enum class TemporalState {
    Upcoming,
    DueSoon,
    Overdue,
    Completed,
    NoDeadline,
}

val DefaultWarningWindow: Duration = Duration.ofHours(24)

/**
 * Pure function: the same inputs always give the same state. The state is never
 * stored, because it goes stale as time passes.
 */
fun calculateTemporalState(
    now: Instant,
    deadline: Deadline,
    isCompleted: Boolean,
    warningWindow: Duration = DefaultWarningWindow,
): TemporalState {
    if (isCompleted) return TemporalState.Completed
    val end = deadline.effectiveInstant() ?: return TemporalState.NoDeadline
    return when {
        now >= end -> TemporalState.Overdue
        now >= end.minus(warningWindow) -> TemporalState.DueSoon
        else -> TemporalState.Upcoming
    }
}

sealed interface Countdown {
    val duration: Duration

    /** Time left until the deadline. */
    data class Until(override val duration: Duration) : Countdown

    /** Time elapsed since the deadline passed. Zero means it is due right now. */
    data class Since(override val duration: Duration) : Countdown
}

/** Null when there is no deadline. Text formatting is left to the UI. */
fun countdownOf(now: Instant, deadline: Deadline): Countdown? {
    val end = deadline.effectiveInstant() ?: return null
    return if (now < end) {
        Countdown.Until(Duration.between(now, end))
    } else {
        Countdown.Since(Duration.between(end, now))
    }
}