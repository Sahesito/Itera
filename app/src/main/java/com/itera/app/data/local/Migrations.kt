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