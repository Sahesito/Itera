package com.itera.app.data.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

const val ACTION_MARK_DONE = "com.itera.app.action.MARK_DONE"

/** The "Mark as done" button of a reminder notification. */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MARK_DONE) return
        val activityId = intent.getStringExtra(EXTRA_ACTIVITY_ID) ?: return
        val repository = EntryPointAccessors
            .fromApplication(context.applicationContext, ReminderEntryPoint::class.java)
            .activityRepository()

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                // Completing also cancels the remaining reminders and clears the notification.
                repository.setCompleted(activityId, completed = true)
            } finally {
                pending.finish()
            }
        }
    }
}