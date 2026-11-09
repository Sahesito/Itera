package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.SubtaskEntity
import kotlinx.coroutines.flow.Flow
import com.itera.app.data.local.relation.SubtaskCount
@Dao
interface SubtaskDao {
    @Query("SELECT * FROM activity_subtasks WHERE activityId = :activityId ORDER BY position ASC")
    fun observeFor(activityId: String): Flow<List<SubtaskEntity>>

    @Upsert
    suspend fun upsertAll(subtasks: List<SubtaskEntity>)

    @Query("UPDATE activity_subtasks SET isDone = :done WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean)

    @Query("DELETE FROM activity_subtasks WHERE activityId = :activityId")
    suspend fun deleteForActivity(activityId: String)

    @Query(
        "SELECT activityId, COUNT(*) AS total, COALESCE(SUM(isDone), 0) AS done " +
                "FROM activity_subtasks GROUP BY activityId",
    )
    fun observeCounts(): Flow<List<SubtaskCount>>
}