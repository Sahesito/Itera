package com.itera.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority

enum class DeadlineKind { NONE, DATE_ONLY, EXACT }

/**
 * Deadline columns:
 *  - NONE:      every due* column is null.
 *  - DATE_ONLY: dueLocalEpochDay + dueZoneId, no time.
 *  - EXACT:     dueAtUtcMs + dueZoneId (the zone the user picked it in).
 * dueEffectiveAtMs is the instant from which the activity counts as overdue. It is
 * derived from the columns above and exists only for sorting and querying.
 */
@Entity(
    tableName = "activities",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("subjectId"),
        Index("dueEffectiveAtMs"),
        Index("isCompleted"),
    ],
)
data class ActivityEntity(
    @PrimaryKey val id: String,
    val subjectId: String?,
    val type: ActivityType,
    /** Only used when [type] is OTHER. */
    val customTypeLabel: String? = null,
    val title: String,
    val description: String = "",
    val notes: String = "",
    val priority: Priority = Priority.MEDIUM,
    val isCompleted: Boolean = false,
    val completedAtMs: Long? = null,
    val dueKind: DeadlineKind = DeadlineKind.NONE,
    val dueLocalEpochDay: Long? = null,
    val dueAtUtcMs: Long? = null,
    val dueZoneId: String? = null,
    val dueEffectiveAtMs: Long? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)