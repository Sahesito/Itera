package com.itera.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the table that remembers which reminders are armed. Existing data is untouched. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `scheduled_reminders` (" +
                    "`reminderId` TEXT NOT NULL, " +
                    "`activityId` TEXT NOT NULL, " +
                    "`triggerAtMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`reminderId`))",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_scheduled_reminders_activityId` " +
                    "ON `scheduled_reminders` (`activityId`)",
        )
    }
}

/**
 * Adds the grading scale to subjects (existing subjects get the defaults) and the tables for
 * attendance and assessments. Existing data is untouched.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `subjects` ADD COLUMN `gradeMax` REAL NOT NULL DEFAULT 20.0")
        db.execSQL("ALTER TABLE `subjects` ADD COLUMN `passingGrade` REAL NOT NULL DEFAULT 11.0")
        db.execSQL("ALTER TABLE `subjects` ADD COLUMN `minAttendancePercent` INTEGER NOT NULL DEFAULT 70")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `attendance_records` (" +
                    "`id` TEXT NOT NULL, " +
                    "`subjectId` TEXT NOT NULL, " +
                    "`dateEpochDay` INTEGER NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "`createdAtMs` INTEGER NOT NULL, " +
                    "`updatedAtMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_records_subjectId_dateEpochDay` " +
                    "ON `attendance_records` (`subjectId`, `dateEpochDay`)",
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `assessments` (" +
                    "`id` TEXT NOT NULL, " +
                    "`subjectId` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`weight` REAL NOT NULL, " +
                    "`score` REAL, " +
                    "`createdAtMs` INTEGER NOT NULL, " +
                    "`updatedAtMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_assessments_subjectId` ON `assessments` (`subjectId`)")
    }
}