package com.itera.app.domain.model

import java.time.LocalDate

enum class AttendanceStatus { PRESENT, LATE, ABSENT, EXCUSED }

data class AttendanceRecord(
    val id: String,
    val subjectId: String,
    val date: LocalDate,
    val status: AttendanceStatus,
    val note: String,
)

data class Assessment(
    val id: String,
    val subjectId: String,
    val name: String,
    /** Percentage of the final grade, from 0 to 100. */
    val weight: Double,
    /** Null until it is graded. Uses the subject's scale. */
    val score: Double?,
)

/** A null [id] means a new assessment. */
data class AssessmentDraft(
    val id: String? = null,
    val subjectId: String,
    val name: String,
    val weight: Double,
    val score: Double? = null,
)