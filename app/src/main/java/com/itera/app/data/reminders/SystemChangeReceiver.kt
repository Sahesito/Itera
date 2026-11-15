package com.itera.app.data.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reboot, clock change or time zone change: alarms may be gone or wrong, so check them all. */
class SystemChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderWork.enqueueReconcile(context)
    }
}