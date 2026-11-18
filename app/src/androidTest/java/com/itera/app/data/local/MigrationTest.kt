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

    @Test
    fun migrating_from_2_to_3_adds_the_grading_defaults_and_the_academic_tables() {
        helper.createDatabase(databaseName, 2).apply {
            execSQL(
                "INSERT INTO subjects (id, name, colorId, isArchived, createdAtMs, updatedAtMs) " +
                        "VALUES ('s1', 'Calculus', 'blue', 0, 1, 1)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 3, true, MIGRATION_2_3)

        migrated.query("SELECT gradeMax, passingGrade, minAttendancePercent FROM subjects WHERE id = 's1'")
            .use { cursor ->
                cursor.moveToFirst()
                assertEquals(20.0, cursor.getDouble(0), 0.0)
                assertEquals(11.0, cursor.getDouble(1), 0.0)
                assertEquals(70, cursor.getInt(2))
            }
        migrated.execSQL(
            "INSERT INTO attendance_records (id, subjectId, dateEpochDay, status, note, createdAtMs, updatedAtMs) " +
                    "VALUES ('a1', 's1', 20400, 'PRESENT', '', 1, 1)",
        )
        migrated.execSQL(
            "INSERT INTO assessments (id, subjectId, name, weight, score, createdAtMs, updatedAtMs) " +
                    "VALUES ('m1', 's1', 'Midterm', 30.0, NULL, 1, 1)",
        )
        migrated.query("SELECT COUNT(*) FROM attendance_records").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migrating_all_the_way_from_1_to_3_works() {
        helper.createDatabase(databaseName, 1).apply { close() }

        helper.runMigrationsAndValidate(databaseName, 3, true, MIGRATION_1_2, MIGRATION_2_3)
    }
}