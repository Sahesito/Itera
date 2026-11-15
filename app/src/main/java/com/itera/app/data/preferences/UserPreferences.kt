package com.itera.app.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.Duration

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Hours before the deadline at which an activity counts as "due soon". */
val AllowedWarningWindowHours: List<Int> = listOf(6, 12, 24, 48)

const val DefaultWarningWindowHours: Int = 24

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val warningWindowHours: Int = DefaultWarningWindowHours,
    val remindersEnabled: Boolean = true,
) {
    val warningWindow: Duration
        get() = Duration.ofHours(warningWindowHours.toLong())
}

internal object PreferenceKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val WARNING_WINDOW_HOURS = intPreferencesKey("warning_window_hours")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
}