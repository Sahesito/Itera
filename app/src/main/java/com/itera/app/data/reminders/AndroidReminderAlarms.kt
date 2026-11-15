package com.itera.app.data.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.itera.app.domain.reminders.PlannedReminder
import com.itera.app.domain.reminders.ReminderAlarms
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

const val ACTION_REMINDER_FIRED = "com.itera.app.action.REMINDER_FIRED"
const val EXTRA_REMINDER_ID = "com.itera.app.extra.REMINDER_ID"
const val EXTRA_ACTIVITY_ID = "com.itera.app.extra.ACTIVITY_ID"

/**
 * Inexact alarms that are allowed to fire while the device is idle. They never fire early
 * and need no special permission; Android may delay them by a few minutes. Each reminder has
 * its own PendingIntent (identified by a URI), so arming it twice replaces it instead of duplicating it.
 */
@Singleton
class AndroidReminderAlarms @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderAlarms {

    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(reminder: PlannedReminder) {
        val intent = intentFor(reminder.reminderId).putExtra(EXTRA_ACTIVITY_ID, reminder.activityId)
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.triggerAt.toEpochMilli(),
            pending,
        )
    }

    override fun cancel(reminderId: String) {
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            intentFor(reminderId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    private fun intentFor(reminderId: String): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_REMINDER_FIRED)
            .setData(Uri.parse("itera://reminder/$reminderId"))
            .putExtra(EXTRA_REMINDER_ID, reminderId)
}