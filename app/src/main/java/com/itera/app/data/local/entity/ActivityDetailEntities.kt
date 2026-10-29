package com.itera.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.itera.app.domain.model.MaterialKind
import com.itera.app.domain.model.ReminderKind

@Entity(
    tableName = "activity_subtasks",
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("activityId")],
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val title: String,
    val isDone: Boolean = false,
    val position: Int,
)

/**
 * A reminder rule, not a fixed date, so it can be recalculated when the deadline changes.
 *  - BEFORE_DEADLINE: uses [offsetMinutes].
 *  - DAY_BEFORE_AT:   uses [timeOfDayMinutes] (minutes after midnight, e.g. 21:00 = 1260).
 */
@Entity(
    tableName = "activity_reminders",
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("activityId")],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val kind: ReminderKind,
    val offsetMinutes: Int? = null,
    val timeOfDayMinutes: Int? = null,
    val isEnabled: Boolean = true,
)

@Entity(
    tableName = "materials",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("subjectId")],
)
data class MaterialEntity(
    @PrimaryKey val id: String,
    val subjectId: String?,
    val title: String,
    val kind: MaterialKind,
    /** A web link or a content URI. Null for plain notes. */
    val uri: String? = null,
    val notes: String = "",
    val createdAtMs: Long,
)

/** Links a material to an activity without duplicating it. */
@Entity(
    tableName = "activity_materials",
    primaryKeys = ["activityId", "materialId"],
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MaterialEntity::class,
            parentColumns = ["id"],
            childColumns = ["materialId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("materialId")],
)
data class ActivityMaterialCrossRef(
    val activityId: String,
    val materialId: String,
)