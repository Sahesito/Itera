package com.itera.app.ui.subjects

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Accepts a dot or a comma as the decimal separator. Null for blank or invalid text. */
fun parseDecimal(text: String): Double? {
    val normalized = text.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    if (!normalized.all { it in '0'..'9' || it == '.' }) return null
    if (normalized.count { it == '.' } > 1) return null
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Keeps digits and a single separator, so the field can only hold something parseable. */
fun filterDecimal(input: String, maxLength: Int = 7): String {
    val out = StringBuilder()
    var separatorSeen = false
    for (char in input) {
        when {
            char in '0'..'9' -> out.append(char)
            (char == '.' || char == ',') && !separatorSeen -> {
                separatorSeen = true
                out.append(char)
            }
        }
        if (out.length >= maxLength) break
    }
    return out.toString()
}

/** Up to two decimals, without trailing zeros: 12.0 becomes "12" and 11.256 becomes "11.26". */
fun formatNumber(value: Double, locale: Locale = Locale.getDefault()): String =
    DecimalFormat("0.##", DecimalFormatSymbols(locale))
        .apply { roundingMode = RoundingMode.HALF_UP }
        .format(value)