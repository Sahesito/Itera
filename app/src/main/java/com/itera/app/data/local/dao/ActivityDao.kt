package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.relation.ActivityWithDetails
import kotlinx.coroutines.flow.Flow

/**
 * There is deliberately no "overdue" query: whether an activity is overdue changes
 * with time, so it is calculated from the deadline instead of being stored or filtered here.
 */
@Dao
interface ActivityDao {
    @Upsert
    suspend fun upsert(activity: ActivityEntity)

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getById(id: String): ActivityEntity?

    @Transaction
    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getDetails(id: String): ActivityWithDetails?

    @Transaction
    @Query("SELECT * FROM activities WHERE id = :id")
    fun observeDetails(id: String): Flow<ActivityWithDetails?>

    @Query(
        "SELECT * FROM activities " +
                "ORDER BY dueEffectiveAtMs IS NULL, dueEffectiveAtMs ASC, createdAtMs ASC",
    )
    fun observeAll(): Flow<List<ActivityEntity>>

    @Query(
        "SELECT * FROM activities WHERE isCompleted = 0 " +
                "ORDER BY dueEffectiveAtMs IS NULL, dueEffectiveAtMs ASC, createdAtMs ASC",
    )
    fun observePending(): Flow<List<ActivityEntity>>

    @Query(
        "SELECT * FROM activities WHERE subjectId = :subjectId " +
                "ORDER BY dueEffectiveAtMs IS NULL, dueEffectiveAtMs ASC, createdAtMs ASC",
    )
    fun observeBySubject(subjectId: String): Flow<List<ActivityEntity>>

    /** Pending activities that have a deadline; used later to schedule reminders. */
    @Query(
        "SELECT * FROM activities WHERE isCompleted = 0 AND dueEffectiveAtMs IS NOT NULL " +
                "ORDER BY dueEffectiveAtMs ASC",
    )
    suspend fun getPendingWithDeadline(): List<ActivityEntity>

    @Query(
        "UPDATE activities SET isCompleted = :completed, completedAtMs = :completedAtMs, " +
                "updatedAtMs = :updatedAtMs WHERE id = :id",
    )
    suspend fun setCompleted(id: String, completed: Boolean, completedAtMs: Long?, updatedAtMs: Long)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteById(id: String)

    @Transaction
    @Query("SELECT * FROM activities WHERE isCompleted = 0 AND dueEffectiveAtMs IS NOT NULL")
    suspend fun getPendingDetails(): List<ActivityWithDetails>
}