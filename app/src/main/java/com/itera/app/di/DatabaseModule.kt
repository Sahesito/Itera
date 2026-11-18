package com.itera.app.di

import android.content.Context
import androidx.room.Room
import com.itera.app.data.local.IteraDatabase
import com.itera.app.data.local.dao.ActivityDao
import com.itera.app.data.local.dao.MaterialDao
import com.itera.app.data.local.dao.ReminderDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.dao.SubtaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.itera.app.data.local.MIGRATION_1_2
import com.itera.app.data.local.dao.ScheduledReminderDao
import com.itera.app.data.local.MIGRATION_2_3
import com.itera.app.data.local.dao.AssessmentDao
import com.itera.app.data.local.dao.AttendanceDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // No destructive fallback on purpose: a schema change must come with a real migration.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): IteraDatabase =
        Room.databaseBuilder(context, IteraDatabase::class.java, IteraDatabase.NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides
    fun provideScheduledReminderDao(db: IteraDatabase): ScheduledReminderDao =
        db.scheduledReminderDao()
    @Provides
    fun provideSubjectDao(db: IteraDatabase): SubjectDao = db.subjectDao()

    @Provides
    fun provideActivityDao(db: IteraDatabase): ActivityDao = db.activityDao()

    @Provides
    fun provideSubtaskDao(db: IteraDatabase): SubtaskDao = db.subtaskDao()

    @Provides
    fun provideReminderDao(db: IteraDatabase): ReminderDao = db.reminderDao()

    @Provides
    fun provideMaterialDao(db: IteraDatabase): MaterialDao = db.materialDao()

    @Provides
    fun provideAttendanceDao(db: IteraDatabase): AttendanceDao = db.attendanceDao()

    @Provides
    fun provideAssessmentDao(db: IteraDatabase): AssessmentDao = db.assessmentDao()
}