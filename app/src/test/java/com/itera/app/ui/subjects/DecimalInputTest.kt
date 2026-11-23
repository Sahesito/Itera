package com.itera.app.ui.subjects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class DecimalInputTest {

    @Test
    fun parsing_accepts_a_dot_or_a_comma() {
        assertEquals(14.5, parseDecimal("14.5")!!, 1e-9)
        assertEquals(14.5, parseDecimal("14,5")!!, 1e-9)
        assertEquals(20.0, parseDecimal(" 20 ")!!, 1e-9)
        assertEquals(5.0, parseDecimal("5.")!!, 1e-9)
    }

    @Test
    fun parsing_rejects_blank_letters_and_repeated_separators() {
        assertNull(parseDecimal(""))
        assertNull(parseDecimal("  "))
        assertNull(parseDecimal("abc"))
        assertNull(parseDecimal("1.2.3"))
        assertNull(parseDecimal("."))
        assertNull(parseDecimal("1e3"))
    }

    @Test
    fun filtering_keeps_digits_and_one_separator_within_the_length() {
        assertEquals("12,5", filterDecimal("12,5abc"))
        assertEquals("1.23", filterDecimal("1.2.3"))
        assertEquals("1234567", filterDecimal("123456789"))
    }

    @Test
    fun formatting_drops_trailing_zeros_and_rounds_half_up() {
        assertEquals("12", formatNumber(12.0, Locale.US))
        assertEquals("14.5", formatNumber(14.5, Locale.US))
        assertEquals("11.25", formatNumber(11.25, Locale.US))
        assertEquals("11.26", formatNumber(11.256, Locale.US))
    }
}