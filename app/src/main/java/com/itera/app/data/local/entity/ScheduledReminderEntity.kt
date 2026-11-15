package com.itera.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A reminder that is currently armed in the system. Deliberately has no foreign key to
 * activities: when an activity is deleted its alarms must still be found and cancelled.
 */
@Entity(
    tableName = "scheduled_reminders",
    indices = [Index("activityId")],
)
data class ScheduledReminderEntity(
    @PrimaryKey val reminderId: String,
    val activityId: String,
    val triggerAtMs: Long,
)