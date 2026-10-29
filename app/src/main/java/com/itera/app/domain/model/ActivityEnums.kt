package com.itera.app.domain.model

enum class ActivityType {
    TASK,
    HOMEWORK,
    INDIVIDUAL_WORK,
    GROUP_PROJECT,
    EXAM,
    QUIZ,
    PRESENTATION,
    REPORT,
    LAB,
    READING,
    DOCUMENT_SUBMISSION,
    PLATFORM_ACTIVITY,
    OTHER,
}

enum class Priority { LOW, MEDIUM, HIGH }

enum class ReminderKind {
    /** Fires a fixed number of minutes before the deadline. */
    BEFORE_DEADLINE,

    /** Fires the day before the deadline at a fixed local time of day. */
    DAY_BEFORE_AT,
}

enum class MaterialKind { LINK, FILE, NOTE }