package com.itera.app.ui.subjects

import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.PassOutlook
import java.util.Locale
import kotlin.math.ceil

/** Rounds up to two decimals, so the grade needed is never understated. */
private fun neededText(value: Double, locale: Locale): String =
    formatNumber(ceil(value * 100.0 - 1e-9) / 100.0, locale)

fun outlookText(
    summary: GradeSummary,
    outlook: PassOutlook,
    gradeMax: Double,
    locale: Locale = Locale.getDefault(),
): String {
    if (summary.totalWeight <= 0.0) return "Add your assessments to see what you need to pass."
    return when (outlook) {
        PassOutlook.AlreadyPassed -> "You have already passed with the points earned so far."
        PassOutlook.Failed -> "Everything is graded and the passing grade was not reached."
        is PassOutlook.Needs ->
            "You need an average of ${neededText(outlook.averageNeeded, locale)} on the remaining " +
                    "${formatNumber(outlook.remainingWeight, locale)}% to pass."
        is PassOutlook.OutOfReach ->
            "You would need ${neededText(outlook.averageNeeded, locale)} on the remaining " +
                    "${formatNumber(outlook.remainingWeight, locale)}%, which is above the maximum " +
                    "of ${formatNumber(gradeMax, locale)}."
    }
}