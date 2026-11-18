package com.itera.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.itera.app.domain.model.AttendanceStatus

/** One record per subject and day; the unique index keeps it that way. */
@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["subjectId", "dateEpochDay"], unique = true)],
)
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val dateEpochDay: Long,
    val status: AttendanceStatus,
    val note: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "assessments",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subjectId")],
)
data class AssessmentEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val name: String,
    val weight: Double,
    val score: Double? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)