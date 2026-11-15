package com.itera.app.data.preferences

import com.itera.app.domain.reminders.ReminderSettings
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesReminderSettings @Inject constructor(
    private val repository: PreferencesRepository,
) : ReminderSettings {
    override suspend fun remindersEnabled(): Boolean = repository.preferences.first().remindersEnabled
}