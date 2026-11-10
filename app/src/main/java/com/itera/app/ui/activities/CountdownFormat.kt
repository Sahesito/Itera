package com.itera.app.ui.activities

import com.itera.app.domain.time.Countdown
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.countdownOf
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun quantity(n: Long, unit: String): String = if (n == 1L) "1 $unit" else "$n $unit" + "s"

private fun join(vararg parts: String?): String = parts.filterNotNull().joinToString(" ")

/**
 * Human text for the time left or elapsed, or null when there is no deadline.
 * Exact deadlines are measured to the minute; date-only deadlines are measured in days.
 */
fun formatCountdown(
    now: Instant,
    deadline: Deadline,
    zone: ZoneId,
    locale: Locale = Locale.getDefault(),
): String? {
    val countdown = countdownOf(now, deadline) ?: return null
    val today = now.atZone(zone).toLocalDate()

    if (deadline is Deadline.DateOnly) {
        return when (countdown) {
            is Countdown.Until -> {
                val days = ChronoUnit.DAYS.between(today, deadline.date)
                when {
                    days <= 0L -> "Due today"
                    days == 1L -> "Due tomorrow"
                    else -> "Due in $days days"
                }
            }
            is Countdown.Since -> {
                val days = ChronoUnit.DAYS.between(deadline.date, today)
                when {
                    days <= 0L -> "Overdue"
                    days == 1L -> "Overdue since yesterday"
                    else -> "Overdue by $days days"
                }
            }
        }
    }

    return when (countdown) {
        is Countdown.Until -> untilText(countdown.duration, deadline as Deadline.Exact, today, zone, locale)
        is Countdown.Since -> sinceText(countdown.duration)
    }
}

private fun untilText(
    duration: Duration,
    deadline: Deadline.Exact,
    today: java.time.LocalDate,
    zone: ZoneId,
    locale: Locale,
): String {
    val seconds = duration.seconds
    if (seconds < 60) return "Due in less than a minute"
    if (seconds < 3_600) {
        val minutes = (seconds + 59) / 60
        return "Due in ${quantity(minutes, "minute")}"
    }
    if (duration < Duration.ofHours(6)) {
        val hours = duration.toHours()
        val minutes = duration.toMinutesPart().toLong()
        return "Due in " + join(
            quantity(hours, "hour"),
            minutes.takeIf { it > 0 }?.let { quantity(it, "minute") },
        )
    }

    val local = deadline.instant.atZone(zone)
    val time = formatTimeShort(local.toLocalTime(), locale)
    return when (local.toLocalDate()) {
        today -> "Due today at $time"
        today.plusDays(1) -> "Due tomorrow at $time"
        else -> {
            val days = duration.toDays()
            val hours = duration.toHoursPart().toLong()
            when {
                days == 0L -> "Due in ${quantity(hours, "hour")}"
                days < 7 -> "Due in " + join(
                    quantity(days, "day"),
                    hours.takeIf { it > 0 }?.let { quantity(it, "hour") },
                )
                else -> "Due in ${quantity(days, "day")}"
            }
        }
    }
}

private fun sinceText(duration: Duration): String {
    val seconds = duration.seconds
    if (seconds < 60) return "Overdue just now"
    if (seconds < 3_600) return "Overdue by ${quantity(duration.toMinutes(), "minute")}"
    if (duration < Duration.ofDays(1)) {
        val hours = duration.toHours()
        val minutes = duration.toMinutesPart().toLong()
        return "Overdue by " + join(
            quantity(hours, "hour"),
            minutes.takeIf { hours < 6 && it > 0 }?.let { quantity(it, "minute") },
        )
    }
    val days = duration.toDays()
    val hours = duration.toHoursPart().toLong()
    return "Overdue by " + join(
        quantity(days, "day"),
        hours.takeIf { days < 7 && it > 0 }?.let { quantity(it, "hour") },
    )
}