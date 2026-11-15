package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.ScheduledReminderEntity

@Dao
interface ScheduledReminderDao {
    @Query("SELECT * FROM scheduled_reminders")
    suspend fun getAll(): List<ScheduledReminderEntity>

    @Query("SELECT * FROM scheduled_reminders WHERE activityId = :activityId")
    suspend fun getForActivity(activityId: String): List<ScheduledReminderEntity>

    @Upsert
    suspend fun upsert(reminder: ScheduledReminderEntity)

    /** Returns 1 when this call removed the row, 0 when someone else already had. Use it to claim a delivery. */
    @Query("DELETE FROM scheduled_reminders WHERE reminderId = :reminderId")
    suspend fun delete(reminderId: String): Int
}