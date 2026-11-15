package com.itera.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Duration

class PreferencesRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun newStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { File(folder.root, "test.preferences_pb") },
    )

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun defaults_are_used_when_nothing_is_stored() {
        runBlocking {
            val repository = PreferencesRepository(newStore())

            val preferences = repository.preferences.first()

            assertEquals(ThemeMode.SYSTEM, preferences.themeMode)
            assertEquals(24, preferences.warningWindowHours)
        }
    }

    @Test
    fun the_theme_mode_is_saved() {
        runBlocking {
            val repository = PreferencesRepository(newStore())

            repository.setThemeMode(ThemeMode.DARK)

            assertEquals(ThemeMode.DARK, repository.preferences.first().themeMode)
        }
    }

    @Test
    fun the_warning_window_is_saved_and_exposed_as_a_duration() {
        runBlocking {
            val repository = PreferencesRepository(newStore())

            repository.setWarningWindowHours(48)

            val preferences = repository.preferences.first()
            assertEquals(48, preferences.warningWindowHours)
            assertEquals(Duration.ofHours(48), preferences.warningWindow)
        }
    }

    @Test
    fun an_unsupported_warning_window_is_rejected() {
        val repository = PreferencesRepository(newStore())

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setWarningWindowHours(5) }
        }
    }

    @Test
    fun unknown_stored_values_fall_back_to_the_defaults() {
        runBlocking {
            val store = newStore()
            store.edit {
                it[PreferenceKeys.THEME_MODE] = "PURPLE"
                it[PreferenceKeys.WARNING_WINDOW_HOURS] = 7
            }

            val preferences = PreferencesRepository(store).preferences.first()

            assertEquals(ThemeMode.SYSTEM, preferences.themeMode)
            assertEquals(24, preferences.warningWindowHours)
        }
    }

    @Test
    fun reminders_are_on_by_default_and_the_switch_is_saved() {
        runBlocking {
            val repository = PreferencesRepository(newStore())
            assertEquals(true, repository.preferences.first().remindersEnabled)

            repository.setRemindersEnabled(false)

            assertEquals(false, repository.preferences.first().remindersEnabled)
        }
    }
}