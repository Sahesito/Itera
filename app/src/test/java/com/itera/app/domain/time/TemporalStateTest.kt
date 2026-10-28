package com.itera.app.domain.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TemporalStateTest {

    private val lima = ZoneId.of("America/Lima")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    // 28 Oct 2026, 23:59 in Lima (UTC-5) = 29 Oct 04:59 UTC
    private val deadline: Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline
    private val end: Instant = deadline.instant

    private fun stateAt(now: Instant, completed: Boolean = false, d: Deadline = deadline) =
        calculateTemporalState(now, d, completed)

    // ---- States ----

    @Test
    fun is_upcoming_when_far_from_the_deadline() {
        assertEquals(TemporalState.Upcoming, stateAt(end.minus(Duration.ofDays(3))))
    }

    @Test
    fun is_due_soon_inside_the_warning_window() {
        assertEquals(TemporalState.DueSoon, stateAt(end.minus(Duration.ofHours(23))))
    }

    @Test
    fun the_exact_window_boundary_counts_as_due_soon() {
        assertEquals(TemporalState.DueSoon, stateAt(end.minus(DefaultWarningWindow)))
        assertEquals(
            TemporalState.Upcoming,
            stateAt(end.minus(DefaultWarningWindow).minusSeconds(1)),
        )
    }

    @Test
    fun a_pending_activity_becomes_overdue_once_the_deadline_passes() {
        assertEquals(TemporalState.DueSoon, stateAt(end.minusSeconds(1)))
        assertEquals(TemporalState.Overdue, stateAt(end))
        assertEquals(TemporalState.Overdue, stateAt(end.plusSeconds(1)))
    }

    @Test
    fun a_completed_activity_is_never_overdue() {
        assertEquals(TemporalState.Completed, stateAt(end.plus(Duration.ofDays(5)), completed = true))
    }

    @Test
    fun a_completed_activity_without_deadline_is_completed() {
        assertEquals(TemporalState.Completed, stateAt(end, completed = true, d = Deadline.None))
    }

    @Test
    fun no_deadline_means_no_temporal_state() {
        assertEquals(TemporalState.NoDeadline, stateAt(end, d = Deadline.None))
    }

    // ---- Midnight ----

    @Test
    fun a_midnight_deadline_flips_exactly_at_midnight() {
        val midnight =
            resolveLocalDeadline(LocalDateTime.of(2026, 10, 29, 0, 0), lima).deadline

        assertEquals(TemporalState.DueSoon, stateAt(midnight.instant.minusSeconds(1), d = midnight))
        assertEquals(TemporalState.Overdue, stateAt(midnight.instant, d = midnight))
    }

    // ---- Date without time ----

    @Test
    fun a_date_only_deadline_is_valid_for_the_whole_day() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        // 30 Oct 23:59:59 in Lima
        assertEquals(
            TemporalState.DueSoon,
            stateAt(Instant.parse("2026-10-31T04:59:59Z"), d = dateOnly),
        )
        // 31 Oct 00:00:00 in Lima
        assertEquals(
            TemporalState.Overdue,
            stateAt(Instant.parse("2026-10-31T05:00:00Z"), d = dateOnly),
        )
    }

    @Test
    fun a_date_only_deadline_uses_its_own_reference_zone() {
        val inLima = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)
        val inTokyo = Deadline.DateOnly(LocalDate.of(2026, 10, 30), tokyo)
        val now = Instant.parse("2026-10-30T16:00:00Z")

        assertEquals(TemporalState.DueSoon, stateAt(now, d = inLima))
        assertEquals(TemporalState.Overdue, stateAt(now, d = inTokyo))
    }

    // ---- Injectable clock and device changes ----

    @Test
    fun the_state_follows_the_clock_without_waiting_real_time() {
        val clock = MutableClock(end.minus(Duration.ofDays(2)))
        assertEquals(TemporalState.Upcoming, stateAt(clock.instant()))

        clock.advanceBy(Duration.ofHours(30))
        assertEquals(TemporalState.DueSoon, stateAt(clock.instant()))

        clock.advanceBy(Duration.ofHours(19))
        assertEquals(TemporalState.Overdue, stateAt(clock.instant()))
    }

    @Test
    fun changing_the_device_time_zone_does_not_move_an_exact_deadline() {
        val clock = MutableClock(end.minus(Duration.ofHours(2)), lima)
        val before = stateAt(clock.instant())

        clock.setZone(tokyo)

        assertEquals(before, stateAt(clock.instant()))
        assertEquals(end, deadline.instant)
        // Same moment, shown in the new device zone and in the reference zone.
        assertEquals(
            LocalDateTime.of(2026, 10, 29, 13, 59),
            LocalDateTime.ofInstant(deadline.instant, clock.zone),
        )
        assertEquals(LocalDateTime.of(2026, 10, 28, 23, 59), deadline.localDateTime())
    }

    @Test
    fun setting_the_device_clock_backwards_returns_the_activity_to_its_earlier_state() {
        val clock = MutableClock(end.plus(Duration.ofHours(1)))
        assertEquals(TemporalState.Overdue, stateAt(clock.instant()))

        clock.setInstant(end.minus(Duration.ofHours(1)))

        assertEquals(TemporalState.DueSoon, stateAt(clock.instant()))
    }

    // ---- Countdown ----

    @Test
    fun counts_down_to_the_deadline() {
        val now = end.minus(Duration.ofDays(2).plusHours(4))

        assertEquals(
            Countdown.Until(Duration.ofDays(2).plusHours(4)),
            countdownOf(now, deadline),
        )
    }

    @Test
    fun counts_up_after_the_deadline() {
        assertEquals(
            Countdown.Since(Duration.ofMinutes(20)),
            countdownOf(end.plus(Duration.ofMinutes(20)), deadline),
        )
    }

    @Test
    fun at_zero_the_countdown_flips_to_since() {
        assertEquals(Countdown.Since(Duration.ZERO), countdownOf(end, deadline))
    }

    @Test
    fun there_is_no_countdown_without_a_deadline() {
        assertNull(countdownOf(end, Deadline.None))
    }

    @Test
    fun the_countdown_shrinks_as_the_clock_advances() {
        val clock = MutableClock(end.minus(Duration.ofMinutes(45)))
        assertEquals(Countdown.Until(Duration.ofMinutes(45)), countdownOf(clock.instant(), deadline))

        clock.advanceBy(Duration.ofMinutes(40))
        assertEquals(Countdown.Until(Duration.ofMinutes(5)), countdownOf(clock.instant(), deadline))
    }
}