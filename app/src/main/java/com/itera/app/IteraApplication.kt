package com.itera.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.itera.app.data.notifications.NotificationChannels
import com.itera.app.data.reminders.ReminderWork
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class IteraApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        ReminderWork.ensurePeriodic(this)
        // Checks the alarms every time the app starts.
        ReminderWork.enqueueReconcile(this)
    }
}