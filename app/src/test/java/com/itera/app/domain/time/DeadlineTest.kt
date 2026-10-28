package com.itera.app.domain.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class DeadlineTest {

    private val lima = ZoneId.of("America/Lima")
    private val newYork = ZoneId.of("America/New_York")

    private fun exact(y: Int, m: Int, d: Int, h: Int, min: Int): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(y, m, d, h, min), lima).deadline

    @Test
    fun creates_an_exact_deadline_from_local_date_and_time() {
        val result = resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima)

        assertEquals(Instant.parse("2026-10-29T04:59:00Z"), result.deadline.instant)
        assertEquals(lima, result.deadline.zone)
        assertEquals(LocalTimeAdjustment.None, result.adjustment)
    }

    @Test
    fun keeps_the_selected_minutes_without_rounding() {
        val result = resolveLocalDeadline(LocalDateTime.of(2026, 11, 2, 17, 43), lima)

        assertEquals(LocalDateTime.of(2026, 11, 2, 17, 43), result.deadline.localDateTime())
    }

    @Test
    fun editing_only_the_date_keeps_the_time_of_day() {
        val original = exact(2026, 10, 28, 23, 59)

        val edited = original.withLocalDate(LocalDate.of(2026, 11, 2))

        assertEquals(LocalDateTime.of(2026, 11, 2, 23, 59), edited.deadline.localDateTime())
        assertEquals(Instant.parse("2026-11-03T04:59:00Z"), edited.deadline.instant)
    }

    @Test
    fun editing_only_the_time_keeps_the_date_and_exact_minutes() {
        val original = exact(2026, 10, 30, 8, 30)

        val edited = original.withLocalTime(LocalTime.of(17, 43))

        assertEquals(LocalDateTime.of(2026, 10, 30, 17, 43), edited.deadline.localDateTime())
    }

    @Test
    fun a_time_skipped_by_a_clock_change_moves_forward_and_reports_it() {
        // New York, 8 March 2026: clocks jump from 02:00 to 03:00, so 02:30 does not exist.
        val result = resolveLocalDeadline(LocalDateTime.of(2026, 3, 8, 2, 30), newYork)

        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), result.deadline.instant)
        assertEquals(LocalTimeAdjustment.ShiftedForwardForGap, result.adjustment)
    }

    @Test
    fun an_ambiguous_time_uses_the_first_occurrence_and_reports_it() {
        // New York, 1 November 2026: 01:30 happens twice. The first one is still summer time.
        val result = resolveLocalDeadline(LocalDateTime.of(2026, 11, 1, 1, 30), newYork)

        assertEquals(Instant.parse("2026-11-01T05:30:00Z"), result.deadline.instant)
        assertEquals(LocalTimeAdjustment.AmbiguousUsedEarlierOffset, result.adjustment)
    }

    @Test
    fun sorts_chronologically_with_date_only_after_exact_times_of_the_same_day() {
        val oct29 = exact(2026, 10, 29, 10, 0)
        val oct30Morning = exact(2026, 10, 30, 8, 30)
        val oct30Night = exact(2026, 10, 30, 23, 59)
        val oct30DateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        val sorted = listOf(Deadline.None, oct30DateOnly, oct30Night, oct29, oct30Morning)
            .sortedWith(DeadlineChronologicalComparator)

        assertEquals(
            listOf(oct29, oct30Morning, oct30Night, oct30DateOnly, Deadline.None),
            sorted,
        )
    }
}