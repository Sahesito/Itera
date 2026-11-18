package com.itera.app.domain.academic

import com.itera.app.domain.model.AttendanceStatus

data class AttendanceSummary(
    val present: Int = 0,
    val late: Int = 0,
    val absent: Int = 0,
    val excused: Int = 0,
) {
    /** Excused sessions count neither for nor against. */
    val counted: Int get() = present + late + absent
    val attended: Int get() = present + late

    /** Null while there are no counted sessions. */
    val percent: Double? get() = if (counted == 0) null else attended * 100.0 / counted
}

fun summarizeAttendance(statuses: List<AttendanceStatus>) = AttendanceSummary(
    present = statuses.count { it == AttendanceStatus.PRESENT },
    late = statuses.count { it == AttendanceStatus.LATE },
    absent = statuses.count { it == AttendanceStatus.ABSENT },
    excused = statuses.count { it == AttendanceStatus.EXCUSED },
)

enum class AttendanceHealth { NO_DATA, OK, AT_RISK, BELOW_MINIMUM }

const val AT_RISK_MARGIN_POINTS = 5

fun attendanceHealth(summary: AttendanceSummary, minPercent: Int): AttendanceHealth {
    val percent = summary.percent ?: return AttendanceHealth.NO_DATA
    return when {
        minPercent <= 0 -> AttendanceHealth.OK
        percent < minPercent -> AttendanceHealth.BELOW_MINIMUM
        percent < minPercent + AT_RISK_MARGIN_POINTS -> AttendanceHealth.AT_RISK
        else -> AttendanceHealth.OK
    }
}

/**
 * How many more classes can be missed before the percentage drops below the minimum.
 * Null when there is no minimum or nothing has been counted yet.
 */
fun absencesLeft(summary: AttendanceSummary, minPercent: Int): Int? {
    if (minPercent <= 0 || summary.counted == 0) return null
    return ((summary.attended * 100) / minPercent - summary.counted).coerceAtLeast(0)
}