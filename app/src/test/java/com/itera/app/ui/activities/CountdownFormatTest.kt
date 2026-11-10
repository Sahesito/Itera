package com.itera.app.ui.activities

import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class CountdownFormatTest {

    private val lima = ZoneId.of("America/Lima")

    private fun exact(month: Int, day: Int, hour: Int, minute: Int): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, month, day, hour, minute), lima).deadline

    // 28 Oct 2026, 23:59 in Lima
    private val deadline = exact(10, 28, 23, 59)

    private fun text(now: Instant, d: Deadline = deadline) =
        formatCountdown(now, d, lima, Locale.US)

    private fun before(duration: Duration) = deadline.instant.minus(duration)
    private fun after(duration: Duration) = deadline.instant.plus(duration)

    @Test
    fun counts_days_and_hours_when_far_away() {
        assertEquals("Due in 2 days 4 hours", text(before(Duration.ofHours(52))))
        assertEquals("Due in 2 days", text(before(Duration.ofDays(2))))
    }

    @Test
    fun says_tomorrow_with_the_time() {
        // 27 Oct 09:00 in Lima
        val now = Instant.parse("2026-10-27T14:00:00Z")

        assertTrue(text(now)!!.startsWith("Due tomorrow at "))
    }

    @Test
    fun says_today_with_the_time_when_more_than_six_hours_remain() {
        // 28 Oct 06:00 in Lima
        val now = Instant.parse("2026-10-28T11:00:00Z")

        assertTrue(text(now)!!.startsWith("Due today at "))
    }

    @Test
    fun counts_hours_and_minutes_when_close() {
        assertEquals("Due in 5 hours 20 minutes", text(before(Duration.ofMinutes(320))))
        assertEquals("Due in 3 hours", text(before(Duration.ofHours(3))))
        assertEquals("Due in 1 hour 1 minute", text(before(Duration.ofMinutes(61))))
    }

    @Test
    fun counts_minutes_inside_the_last_hour() {
        assertEquals("Due in 45 minutes", text(before(Duration.ofMinutes(45))))
        assertEquals("Due in 5 minutes", text(before(Duration.ofMinutes(5))))
        assertEquals("Due in 1 minute", text(before(Duration.ofMinutes(1))))
    }

    @Test
    fun says_less_than_a_minute_at_the_end() {
        assertEquals("Due in less than a minute", text(before(Duration.ofSeconds(30))))
    }

    @Test
    fun flips_to_overdue_at_zero() {
        assertEquals("Overdue just now", text(deadline.instant))
        assertEquals("Overdue just now", text(after(Duration.ofSeconds(30))))
    }

    @Test
    fun counts_how_long_ago_it_was_due() {
        assertEquals("Overdue by 20 minutes", text(after(Duration.ofMinutes(20))))
        assertEquals("Overdue by 3 hours", text(after(Duration.ofHours(3))))
        assertEquals("Overdue by 2 days 5 hours", text(after(Duration.ofHours(53))))
    }

    @Test
    fun a_date_only_deadline_is_counted_in_days() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        // 30 Oct 10:00, 29 Oct 10:00 and 27 Oct 10:00 in Lima
        assertEquals("Due today", text(Instant.parse("2026-10-30T15:00:00Z"), dateOnly))
        assertEquals("Due tomorrow", text(Instant.parse("2026-10-29T15:00:00Z"), dateOnly))
        assertEquals("Due in 3 days", text(Instant.parse("2026-10-27T15:00:00Z"), dateOnly))
    }

    @Test
    fun an_overdue_date_only_deadline_counts_whole_days() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        // 31 Oct 10:00 and 2 Nov 10:00 in Lima
        assertEquals("Overdue since yesterday", text(Instant.parse("2026-10-31T15:00:00Z"), dateOnly))
        assertEquals("Overdue by 3 days", text(Instant.parse("2026-11-02T15:00:00Z"), dateOnly))
    }

    @Test
    fun there_is_no_countdown_without_a_deadline() {
        assertNull(text(Instant.parse("2026-10-29T15:00:00Z"), Deadline.None))
    }
}