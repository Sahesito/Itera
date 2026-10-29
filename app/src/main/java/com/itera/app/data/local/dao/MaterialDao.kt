package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.ActivityMaterialCrossRef
import com.itera.app.data.local.entity.MaterialEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaterialDao {
    @Upsert
    suspend fun upsert(material: MaterialEntity)

    @Query("SELECT * FROM materials ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM materials WHERE subjectId = :subjectId ORDER BY createdAtMs DESC")
    fun observeBySubject(subjectId: String): Flow<List<MaterialEntity>>

    @Query(
        "SELECT m.* FROM materials m " +
                "INNER JOIN activity_materials am ON m.id = am.materialId " +
                "WHERE am.activityId = :activityId ORDER BY m.createdAtMs DESC",
    )
    fun observeForActivity(activityId: String): Flow<List<MaterialEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(ref: ActivityMaterialCrossRef)

    @Query("DELETE FROM activity_materials WHERE activityId = :activityId AND materialId = :materialId")
    suspend fun unlink(activityId: String, materialId: String)

    @Query("DELETE FROM materials WHERE id = :id")
    suspend fun deleteById(id: String)
}