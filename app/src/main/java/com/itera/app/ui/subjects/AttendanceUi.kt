package com.itera.app.ui.subjects

import com.itera.app.domain.academic.AttendanceHealth
import com.itera.app.domain.model.AttendanceStatus
import com.itera.app.ui.theme.IteraColors
import com.itera.app.ui.theme.StatusColors
import kotlin.math.roundToInt

fun AttendanceStatus.label(): String = when (this) {
    AttendanceStatus.PRESENT -> "Present"
    AttendanceStatus.LATE -> "Late"
    AttendanceStatus.ABSENT -> "Absent"
    AttendanceStatus.EXCUSED -> "Excused"
}

fun AttendanceStatus.colors(colors: IteraColors): StatusColors = when (this) {
    AttendanceStatus.PRESENT -> colors.completed
    AttendanceStatus.LATE -> colors.dueSoon
    AttendanceStatus.ABSENT -> colors.overdue
    AttendanceStatus.EXCUSED -> colors.noDeadline
}

fun AttendanceHealth.label(): String = when (this) {
    AttendanceHealth.NO_DATA -> "No data yet"
    AttendanceHealth.OK -> "On track"
    AttendanceHealth.AT_RISK -> "At risk"
    AttendanceHealth.BELOW_MINIMUM -> "Below minimum"
}

fun AttendanceHealth.colors(colors: IteraColors): StatusColors = when (this) {
    AttendanceHealth.NO_DATA -> colors.noDeadline
    AttendanceHealth.OK -> colors.completed
    AttendanceHealth.AT_RISK -> colors.dueSoon
    AttendanceHealth.BELOW_MINIMUM -> colors.overdue
}

fun percentText(percent: Double?): String = percent?.let { "${it.roundToInt()}%" } ?: "-"