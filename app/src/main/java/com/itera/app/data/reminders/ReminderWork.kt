package com.itera.app.data.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Entry points to the WorkManager safety net. Unique names keep it from piling up. */
object ReminderWork {
    private const val RECONCILE_NOW = "reminders-reconcile-now"
    private const val RECONCILE_PERIODIC = "reminders-reconcile-periodic"

    fun enqueueReconcile(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            RECONCILE_NOW,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReminderReconcileWorker>().build(),
        )
    }

    fun ensurePeriodic(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            RECONCILE_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderReconcileWorker>(12, TimeUnit.HOURS).build(),
        )
    }
}