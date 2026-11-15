package com.itera.app.data.reminders

import com.itera.app.data.local.dao.ScheduledReminderDao
import com.itera.app.domain.reminders.ReminderDelivery
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderAlarmHandler @Inject constructor(
    private val scheduledDao: ScheduledReminderDao,
    private val delivery: ReminderDelivery,
) {
    suspend fun handle(reminderId: String, activityId: String) {
        // Claiming the row first makes the delivery happen only once, even if a
        // reconciliation delivers the same reminder at the same moment.
        if (scheduledDao.delete(reminderId) == 0) return
        delivery.deliver(activityId, reminderId)
    }
}