package com.itera.app.data.notifications

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.itera.app.MainActivity
import com.itera.app.R
import com.itera.app.data.local.dao.ActivityDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.mapper.toDomain
import com.itera.app.data.reminders.ACTION_MARK_DONE
import com.itera.app.data.reminders.EXTRA_ACTIVITY_ID
import com.itera.app.data.reminders.ReminderActionReceiver
import com.itera.app.domain.reminders.ReminderDelivery
import com.itera.app.domain.reminders.ReminderSettings
import com.itera.app.domain.reminders.isReminderRelevant
import com.itera.app.ui.activities.formatCountdown
import com.itera.app.ui.activities.formatDeadline
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shows the reminder as a notification. The remaining time is worked out when the notification
 * is shown, so it stays true even if Android delayed the alarm.
 */
@Singleton
class NotificationReminderDelivery @Inject constructor(
    @ApplicationContext private val context: Context,
    private val activityDao: ActivityDao,
    private val subjectDao: SubjectDao,
    private val settings: ReminderSettings,
    private val clock: Clock,
) : ReminderDelivery {

    // The permission is checked through areNotificationsEnabled(), which also covers the user turning them off.
    @SuppressLint("MissingPermission")
    override suspend fun deliver(activityId: String, reminderId: String) {
        if (!settings.remindersEnabled()) return

        val now = clock.instant()
        val zone = clock.zone
        val activity = activityDao.getDetails(activityId)?.toDomain()
        if (activity == null || !isReminderRelevant(activity, reminderId, now)) return

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        NotificationChannels.ensureCreated(context)

        val countdown = formatCountdown(now, activity.deadline, zone).orEmpty()
        val deadlineText = formatDeadline(activity.deadline, zone).primary
        val subjectName = activity.subjectId?.let { subjectDao.getById(it)?.name }
        val notificationId = reminderId.hashCode()

        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val markDone = PendingIntent.getBroadcast(
            context,
            notificationId,
            Intent(context, ReminderActionReceiver::class.java)
                .setAction(ACTION_MARK_DONE)
                .putExtra(EXTRA_ACTIVITY_ID, activityId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DEADLINES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(activity.title)
            .setContentText(countdown)
            .setSubText(subjectName)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$countdown\n$deadlineText"))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "Mark as done", markDone)
            .build()

        // The activity id is the tag, so all of its notifications can be found and dismissed together.
        manager.notify(activityId, notificationId, notification)
    }

    override suspend fun dismiss(activityId: String) {
        val system = context.getSystemService(NotificationManager::class.java)
        system.activeNotifications
            .filter { it.tag == activityId }
            .forEach { system.cancel(it.tag, it.id) }
    }
}