package com.itera.app.di

import com.itera.app.data.local.RoomTransactionRunner
import com.itera.app.data.local.TransactionRunner
import com.itera.app.data.notifications.NotificationReminderDelivery
import com.itera.app.data.preferences.PreferencesReminderSettings
import com.itera.app.data.reminders.AlarmReminderScheduler
import com.itera.app.data.reminders.AndroidReminderAlarms
import com.itera.app.domain.reminders.ReminderAlarms
import com.itera.app.domain.reminders.ReminderDelivery
import com.itera.app.domain.reminders.ReminderScheduler
import com.itera.app.domain.reminders.ReminderSettings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    abstract fun bindTransactionRunner(impl: RoomTransactionRunner): TransactionRunner

    @Binds
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    @Binds
    abstract fun bindReminderAlarms(impl: AndroidReminderAlarms): ReminderAlarms

    @Binds
    abstract fun bindReminderDelivery(impl: NotificationReminderDelivery): ReminderDelivery

    @Binds
    abstract fun bindReminderSettings(impl: PreferencesReminderSettings): ReminderSettings
}