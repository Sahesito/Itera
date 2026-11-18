package com.itera.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** Id from the fixed subject palette, never a raw color value. */
    val colorId: String,
    val isArchived: Boolean = false,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    @ColumnInfo(defaultValue = "20.0") val gradeMax: Double = 20.0,
    @ColumnInfo(defaultValue = "11.0") val passingGrade: Double = 11.0,
    @ColumnInfo(defaultValue = "70") val minAttendancePercent: Int = 70,
)