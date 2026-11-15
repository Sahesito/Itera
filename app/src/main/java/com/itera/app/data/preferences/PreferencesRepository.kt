package com.itera.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { error ->
            // An unreadable file falls back to defaults instead of crashing the app.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toUserPreferences() }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[PreferenceKeys.THEME_MODE] = mode.name }
    }

    suspend fun setWarningWindowHours(hours: Int) {
        require(hours in AllowedWarningWindowHours) { "Unsupported warning window: $hours h" }
        dataStore.edit { it[PreferenceKeys.WARNING_WINDOW_HOURS] = hours }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.REMINDERS_ENABLED] = enabled }
    }
}

private fun Preferences.toUserPreferences(): UserPreferences {
    val theme = this[PreferenceKeys.THEME_MODE]
        ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
        ?: ThemeMode.SYSTEM
    val warningHours = this[PreferenceKeys.WARNING_WINDOW_HOURS]
        ?.takeIf { it in AllowedWarningWindowHours }
        ?: DefaultWarningWindowHours
    return UserPreferences(
        themeMode = theme,
        warningWindowHours = warningHours,
        remindersEnabled = this[PreferenceKeys.REMINDERS_ENABLED] ?: true,
    )
}