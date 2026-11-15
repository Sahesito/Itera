package com.itera.app.data.reminders

import com.itera.app.data.local.dao.ActivityDao
import com.itera.app.data.local.dao.ScheduledReminderDao
import com.itera.app.data.local.entity.ScheduledReminderEntity
import com.itera.app.data.local.mapper.toDomain
import com.itera.app.domain.reminders.ArmedReminder
import com.itera.app.domain.reminders.ReminderAlarms
import com.itera.app.domain.reminders.ReminderDelivery
import com.itera.app.domain.reminders.ReminderDiff
import com.itera.app.domain.reminders.ReminderPlan
import com.itera.app.domain.reminders.ReminderSettings
import com.itera.app.domain.reminders.diffReminders
import com.itera.app.domain.reminders.planReminders
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the armed alarms equal to what the activities say should be armed. Every operation
 * is idempotent, and a lock makes sure two reconciliations never run at the same time.
 * With the master switch off nothing is wanted, so everything armed gets cancelled.
 */
@Singleton
class ReminderReconciler @Inject constructor(
    private val activityDao: ActivityDao,
    private val scheduledDao: ScheduledReminderDao,
    private val alarms: ReminderAlarms,
    private val delivery: ReminderDelivery,
    private val settings: ReminderSettings,
    private val clock: Clock,
) {
    private val lock = Mutex()

    /** After saving, completing or deleting one activity: applies only what changed. */
    suspend fun reconcileActivity(activityId: String) = lock.withLock {
        val now = clock.instant()
        val plan = if (settings.remindersEnabled()) {
            activityDao.getDetails(activityId)
                ?.let { planReminders(it.toDomain(), now, clock.zone) }
                ?: ReminderPlan()
        } else {
            ReminderPlan()
        }
        val armed = scheduledDao.getForActivity(activityId).map { it.toArmed() }
        apply(diffReminders(plan, armed, now))
    }

    /**
     * Full check. Alarms do not survive a reboot or a force stop even though the table says
     * they are armed, so everything still wanted is armed again.
     */
    suspend fun reconcileAll() = lock.withLock {
        val now = clock.instant()
        val zone = clock.zone
        val plan = if (settings.remindersEnabled()) {
            activityDao.getPendingDetails()
                .map { planReminders(it.toDomain(), now, zone) }
                .fold(ReminderPlan()) { total, next -> total + next }
        } else {
            ReminderPlan()
        }
        val armed = scheduledDao.getAll().map { it.toArmed() }
        val diff = diffReminders(plan, armed, now)
        apply(diff.copy(toSchedule = plan.scheduled))
    }

    /** Cancels every alarm of an activity, whatever state the activity is in (it may be gone). */
    suspend fun cancelActivity(activityId: String) = lock.withLock {
        scheduledDao.getForActivity(activityId).forEach { row ->
            alarms.cancel(row.reminderId)
            scheduledDao.delete(row.reminderId)
        }
        delivery.dismiss(activityId)
    }

    private suspend fun apply(diff: ReminderDiff) {
        diff.toCancel.forEach { reminder ->
            alarms.cancel(reminder.reminderId)
            scheduledDao.delete(reminder.reminderId)
        }
        diff.toSchedule.forEach { reminder ->
            alarms.schedule(reminder)
            scheduledDao.upsert(
                ScheduledReminderEntity(
                    reminderId = reminder.reminderId,
                    activityId = reminder.activityId,
                    triggerAtMs = reminder.triggerAt.toEpochMilli(),
                ),
            )
        }
        diff.toDeliverNow.forEach { reminder ->
            alarms.cancel(reminder.reminderId)
            // Claiming the row first guarantees the reminder is delivered only once.
            if (scheduledDao.delete(reminder.reminderId) > 0) {
                delivery.deliver(reminder.activityId, reminder.reminderId)
            }
        }
    }
}

private fun ScheduledReminderEntity.toArmed() = ArmedReminder(
    reminderId = reminderId,
    activityId = activityId,
    triggerAt = Instant.ofEpochMilli(triggerAtMs),
)