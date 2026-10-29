package com.itera.app.data.local.entity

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
)