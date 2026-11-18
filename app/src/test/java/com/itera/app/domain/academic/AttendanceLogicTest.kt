package com.itera.app.domain.academic

import com.itera.app.domain.model.AttendanceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceLogicTest {

    @Test
    fun late_counts_as_attended_and_excused_counts_for_nothing() {
        val summary = summarizeAttendance(
            listOf(
                AttendanceStatus.PRESENT,
                AttendanceStatus.PRESENT,
                AttendanceStatus.LATE,
                AttendanceStatus.ABSENT,
                AttendanceStatus.EXCUSED,
            ),
        )

        assertEquals(4, summary.counted)
        assertEquals(3, summary.attended)
        assertEquals(75.0, summary.percent!!, 1e-9)
    }

    @Test
    fun without_counted_sessions_there_is_no_percentage() {
        val onlyExcused = summarizeAttendance(listOf(AttendanceStatus.EXCUSED))

        assertNull(summarizeAttendance(emptyList()).percent)
        assertNull(onlyExcused.percent)
        assertEquals(AttendanceHealth.NO_DATA, attendanceHealth(onlyExcused, 70))
    }

    @Test
    fun health_follows_the_minimum_with_a_five_point_margin() {
        fun health(attended: Int, absent: Int, min: Int = 70) =
            attendanceHealth(AttendanceSummary(present = attended, absent = absent), min)

        assertEquals(AttendanceHealth.BELOW_MINIMUM, health(attended = 6, absent = 4)) // 60 %
        assertEquals(AttendanceHealth.AT_RISK, health(attended = 7, absent = 3)) // 70 %
        assertEquals(AttendanceHealth.AT_RISK, health(attended = 37, absent = 13)) // 74 %
        assertEquals(AttendanceHealth.OK, health(attended = 15, absent = 5)) // 75 %
        assertEquals(AttendanceHealth.OK, health(attended = 1, absent = 9, min = 0)) // no minimum
    }

    @Test
    fun absences_left_before_dropping_below_the_minimum() {
        fun left(attended: Int, absent: Int, min: Int = 70) =
            absencesLeft(AttendanceSummary(present = attended, absent = absent), min)

        assertEquals(1, left(attended = 8, absent = 2)) // 80 %: 8/11 is still above 70 %
        assertEquals(0, left(attended = 7, absent = 3)) // exactly 70 %
        assertEquals(0, left(attended = 5, absent = 5)) // already below
        assertNull(left(attended = 8, absent = 2, min = 0))
        assertNull(absencesLeft(AttendanceSummary(), 70))
    }
}