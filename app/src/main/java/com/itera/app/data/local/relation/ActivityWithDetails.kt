package com.itera.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.ActivityMaterialCrossRef
import com.itera.app.data.local.entity.MaterialEntity
import com.itera.app.data.local.entity.ReminderEntity
import com.itera.app.data.local.entity.SubtaskEntity

data class ActivityWithDetails(
    @Embedded val activity: ActivityEntity,
    @Relation(parentColumn = "id", entityColumn = "activityId")
    val subtasks: List<SubtaskEntity>,
    @Relation(parentColumn = "id", entityColumn = "activityId")
    val reminders: List<ReminderEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ActivityMaterialCrossRef::class,
            parentColumn = "activityId",
            entityColumn = "materialId",
        ),
    )
    val materials: List<MaterialEntity>,
)