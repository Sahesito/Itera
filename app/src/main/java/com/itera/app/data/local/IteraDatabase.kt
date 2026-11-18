package com.itera.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.itera.app.data.local.dao.ActivityDao
import com.itera.app.data.local.dao.AssessmentDao
import com.itera.app.data.local.dao.AttendanceDao
import com.itera.app.data.local.dao.MaterialDao
import com.itera.app.data.local.dao.ReminderDao
import com.itera.app.data.local.dao.ScheduledReminderDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.dao.SubtaskDao
import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.ActivityMaterialCrossRef
import com.itera.app.data.local.entity.AssessmentEntity
import com.itera.app.data.local.entity.AttendanceRecordEntity
import com.itera.app.data.local.entity.MaterialEntity
import com.itera.app.data.local.entity.ReminderEntity
import com.itera.app.data.local.entity.ScheduledReminderEntity
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.data.local.entity.SubtaskEntity

@Database(
    entities = [
        SubjectEntity::class,
        ActivityEntity::class,
        SubtaskEntity::class,
        ReminderEntity::class,
        MaterialEntity::class,
        ActivityMaterialCrossRef::class,
        ScheduledReminderEntity::class,
        AttendanceRecordEntity::class,
        AssessmentEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class IteraDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun activityDao(): ActivityDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun materialDao(): MaterialDao
    abstract fun scheduledReminderDao(): ScheduledReminderDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun assessmentDao(): AssessmentDao

    companion object {
        const val NAME = "itera.db"
    }
}