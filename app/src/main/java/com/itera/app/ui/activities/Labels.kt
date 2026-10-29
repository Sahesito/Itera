package com.itera.app.ui.activities

import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority

fun ActivityType.label(customLabel: String? = null): String = when (this) {
    ActivityType.TASK -> "Task"
    ActivityType.HOMEWORK -> "Homework"
    ActivityType.INDIVIDUAL_WORK -> "Individual work"
    ActivityType.GROUP_PROJECT -> "Group project"
    ActivityType.EXAM -> "Exam"
    ActivityType.QUIZ -> "Quiz"
    ActivityType.PRESENTATION -> "Presentation"
    ActivityType.REPORT -> "Report"
    ActivityType.LAB -> "Lab"
    ActivityType.READING -> "Reading"
    ActivityType.DOCUMENT_SUBMISSION -> "Document submission"
    ActivityType.PLATFORM_ACTIVITY -> "Platform activity"
    ActivityType.OTHER -> customLabel?.takeIf { it.isNotBlank() } ?: "Other"
}

fun Priority.label(): String = when (this) {
    Priority.LOW -> "Low"
    Priority.MEDIUM -> "Medium"
    Priority.HIGH -> "High"
}