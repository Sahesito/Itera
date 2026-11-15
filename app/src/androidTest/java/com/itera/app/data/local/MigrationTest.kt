package com.itera.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val databaseName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        IteraDatabase::class.java,
    )

    @Test
    fun migrating_from_1_to_2_keeps_existing_data_and_adds_the_scheduled_table() {
        helper.createDatabase(databaseName, 1).apply {
            execSQL(
                "INSERT INTO subjects (id, name, colorId, isArchived, createdAtMs, updatedAtMs) " +
                        "VALUES ('s1', 'Calculus', 'blue', 0, 1, 1)",
            )
            execSQL(
                "INSERT INTO activities (id, subjectId, type, title, description, notes, priority, " +
                        "isCompleted, dueKind, createdAtMs, updatedAtMs) " +
                        "VALUES ('a1', 's1', 'TASK', 'Essay', '', '', 'MEDIUM', 0, 'NONE', 1, 1)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 2, true, MIGRATION_1_2)

        migrated.query("SELECT title FROM activities WHERE id = 'a1'").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("Essay", cursor.getString(0))
        }
        migrated.execSQL(
            "INSERT INTO scheduled_reminders (reminderId, activityId, triggerAtMs) VALUES ('r1', 'a1', 5)",
        )
        migrated.query("SELECT COUNT(*) FROM scheduled_reminders").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
    }
}