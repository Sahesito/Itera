package com.itera.app.domain.reminders

interface ReminderDelivery {
    /** Shows the reminder, after checking that it still makes sense. */
    suspend fun deliver(activityId: String, reminderId: String)

    /** Removes any notification of the activity that is still on screen. */
    suspend fun dismiss(activityId: String)
}