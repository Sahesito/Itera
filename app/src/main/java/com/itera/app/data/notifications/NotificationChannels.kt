package com.itera.app.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

const val CHANNEL_DEADLINES = "deadlines"

object NotificationChannels {
    /** Safe to call as often as needed; creating an existing channel changes nothing. */
    fun ensureCreated(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_DEADLINES,
            "Deadline reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Reminders before your assignments, exams and projects are due."
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}