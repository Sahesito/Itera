package com.itera.app.domain.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MinuteBoundaryTest {

    @Test
    fun waits_a_full_minute_when_exactly_on_a_minute() {
        assertEquals(60_000L, millisUntilNextMinute(Instant.parse("2026-10-29T15:00:00Z")))
    }

    @Test
    fun waits_the_remaining_time_inside_a_minute() {
        assertEquals(500L, millisUntilNextMinute(Instant.parse("2026-10-29T15:00:59.500Z")))
        assertEquals(45_000L, millisUntilNextMinute(Instant.parse("2026-10-29T15:00:15Z")))
    }
}