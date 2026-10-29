package com.itera.app.domain.reminders

interface ReminderScheduler {
    /**
     * Replaces every pending reminder of the activity with the ones its current rules
     * produce. Must be idempotent: calling it twice leaves exactly the same reminders.
     */
    suspend fun reschedule(activityId: String)

    /** Cancels every pending reminder of the activity. */
    suspend fun cancel(activityId: String)
}