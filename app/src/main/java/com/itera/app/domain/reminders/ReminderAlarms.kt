package com.itera.app.domain.reminders

/** Arms and cancels the system alarm of a single reminder. Arming again replaces the previous alarm. */
interface ReminderAlarms {
    fun schedule(reminder: PlannedReminder)
    fun cancel(reminderId: String)
}