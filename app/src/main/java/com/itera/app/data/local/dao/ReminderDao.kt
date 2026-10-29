package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.ReminderEntity

@Dao
interface ReminderDao {
    @Query("SELECT * FROM activity_reminders WHERE activityId = :activityId")
    suspend fun getForActivity(activityId: String): List<ReminderEntity>

    @Upsert
    suspend fun upsertAll(reminders: List<ReminderEntity>)

    @Query("DELETE FROM activity_reminders WHERE activityId = :activityId")
    suspend fun deleteForActivity(activityId: String)
}