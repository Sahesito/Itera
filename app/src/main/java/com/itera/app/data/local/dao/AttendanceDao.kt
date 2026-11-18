package com.itera.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.itera.app.data.local.entity.AttendanceRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records WHERE subjectId = :subjectId ORDER BY dateEpochDay DESC")
    fun observeForSubject(subjectId: String): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE subjectId = :subjectId AND dateEpochDay = :day")
    suspend fun getForDay(subjectId: String, day: Long): AttendanceRecordEntity?

    @Upsert
    suspend fun upsert(record: AttendanceRecordEntity)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteById(id: String)
}