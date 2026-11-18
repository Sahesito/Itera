package com.itera.app.domain.model

data class Subject(
    val id: String,
    val name: String,
    val colorId: String,
    val isArchived: Boolean,
    /** Top of the grading scale. */
    val gradeMax: Double = 20.0,
    val passingGrade: Double = 11.0,
    /** Minimum attendance percentage; 0 means there is no minimum. */
    val minAttendancePercent: Int = 70,
)