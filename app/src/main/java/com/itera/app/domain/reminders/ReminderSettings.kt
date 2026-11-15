package com.itera.app.domain.reminders

/** The user's master switch for reminders. */
interface ReminderSettings {
    suspend fun remindersEnabled(): Boolean
}