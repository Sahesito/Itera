package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.AssessmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM assessments WHERE subjectId = :subjectId ORDER BY createdAtMs ASC")
    fun observeForSubject(subjectId: String): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments")
    fun observeAll(): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments WHERE id = :id")
    suspend fun getById(id: String): AssessmentEntity?

    /** Sum of the weights of the subject's other assessments. */
    @Query("SELECT COALESCE(SUM(weight), 0.0) FROM assessments WHERE subjectId = :subjectId AND id != :excludeId")
    suspend fun totalWeight(subjectId: String, excludeId: String): Double

    @Query("SELECT MAX(score) FROM assessments WHERE subjectId = :subjectId")
    suspend fun highestScore(subjectId: String): Double?

    @Upsert
    suspend fun upsert(assessment: AssessmentEntity)

    @Query("DELETE FROM assessments WHERE id = :id")
    suspend fun deleteById(id: String)
}