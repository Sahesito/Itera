package com.itera.app.ui.activities

import com.itera.app.domain.time.Deadline
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

data class DeadlineText(
    val primary: String,
    /** Set only when the reference zone shows a different clock time than the device. */
    val referenceNote: String? = null,
)

fun formatDateFull(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)

fun formatTimeShort(time: LocalTime, locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)

/** Text for lists and detail views. Exact deadlines are shown in the device zone. */
fun formatDeadline(
    deadline: Deadline,
    deviceZone: ZoneId,
    locale: Locale = Locale.getDefault(),
): DeadlineText {
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

    return when (deadline) {
        Deadline.None -> DeadlineText("No deadline")
        is Deadline.DateOnly ->
            DeadlineText("${dateFormat.format(deadline.date)} · time not set")
        is Deadline.Exact -> {
            val shown = deadline.instant.atZone(deviceZone)
            val reference = deadline.instant.atZone(deadline.zone)
            val note = if (shown.offset != reference.offset) {
                "${timeFormat.format(reference)} in ${deadline.zone.id}"
            } else {
                null
            }
            DeadlineText(
                primary = "${dateFormat.format(shown)} · ${timeFormat.format(shown)}",
                referenceNote = note,
            )
        }
    }
}