package com.itera.app.data.reminders

import com.itera.app.data.repository.ActivityRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Lets broadcast receivers, which Android creates itself, reach the objects Hilt manages. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun alarmHandler(): ReminderAlarmHandler
    fun activityRepository(): ActivityRepository
}