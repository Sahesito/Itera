package com.itera.app.data.reminders

import com.itera.app.domain.reminders.ReminderScheduler
import javax.inject.Inject
import javax.inject.Singleton

/** Placeholder until step 12 replaces it with a WorkManager implementation. */
@Singleton
class NoOpReminderScheduler @Inject constructor() : ReminderScheduler {
    override suspend fun reschedule(activityId: String) = Unit
    override suspend fun cancel(activityId: String) = Unit
}