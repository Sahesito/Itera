package com.itera.app.ui.activities

import com.itera.app.domain.time.Deadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class DeadlineFormatTest {

    private val lima = ZoneId.of("America/Lima")
    private val bogota = ZoneId.of("America/Bogota")
    private val tokyo = ZoneId.of("Asia/Tokyo")
    private val exact = Deadline.Exact(Instant.parse("2026-10-29T04:59:00Z"), lima)

    @Test
    fun no_deadline_is_stated_plainly() {
        assertEquals("No deadline", formatDeadline(Deadline.None, lima, Locale.US).primary)
    }

    @Test
    fun a_date_only_deadline_says_the_time_is_not_set() {
        val text = formatDeadline(Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima), lima, Locale.US)

        assertTrue(text.primary.contains("Oct 30, 2026"))
        assertTrue(text.primary.contains("time not set"))
    }

    @Test
    fun there_is_no_note_when_the_device_shows_the_same_clock_time() {
        assertNull(formatDeadline(exact, bogota, Locale.US).referenceNote)
    }

    @Test
    fun a_note_with_the_reference_zone_appears_when_the_device_zone_differs() {
        val text = formatDeadline(exact, tokyo, Locale.US)

        assertTrue(text.primary.contains("Oct 29, 2026"))
        assertNotNull(text.referenceNote)
        assertTrue(text.referenceNote!!.contains("America/Lima"))
    }
}