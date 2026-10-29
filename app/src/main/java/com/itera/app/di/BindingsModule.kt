package com.itera.app.di

import com.itera.app.data.local.RoomTransactionRunner
import com.itera.app.data.local.TransactionRunner
import com.itera.app.data.reminders.NoOpReminderScheduler
import com.itera.app.domain.reminders.ReminderScheduler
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
    abstract fun bindReminderScheduler(impl: NoOpReminderScheduler): ReminderScheduler
}