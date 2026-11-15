package com.itera.app.data.reminders

import com.itera.app.domain.reminders.ReminderScheduler
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmReminderScheduler @Inject constructor(
    private val reconciler: ReminderReconciler,
) : ReminderScheduler {
    override suspend fun reschedule(activityId: String) = reconciler.reconcileActivity(activityId)
    override suspend fun cancel(activityId: String) = reconciler.cancelActivity(activityId)
}