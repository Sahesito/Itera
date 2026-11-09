package com.itera.app.data.repository

import com.itera.app.data.local.TransactionRunner
import com.itera.app.data.local.dao.ActivityDao
import com.itera.app.data.local.dao.ReminderDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.dao.SubtaskDao
import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.SubtaskEntity
import com.itera.app.data.local.mapper.deadline
import com.itera.app.data.local.mapper.toDomain
import com.itera.app.data.local.mapper.toEntity
import com.itera.app.data.local.mapper.toSummary
import com.itera.app.data.local.mapper.withDeadline
import com.itera.app.domain.model.Activity
import com.itera.app.domain.model.ActivityDraft
import com.itera.app.domain.model.ActivityError
import com.itera.app.domain.model.ActivitySummary
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.validate
import com.itera.app.domain.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import com.itera.app.data.local.entity.ActivityEntity as ActivityRow
import com.itera.app.data.local.relation.SubtaskCount
import kotlinx.coroutines.flow.combine

sealed interface SaveActivityResult {
    data class Saved(val id: String, val deadlineChanged: Boolean) : SaveActivityResult
    data class Invalid(val error: ActivityError) : SaveActivityResult
}

@Singleton
class ActivityRepository @Inject constructor(
    private val activityDao: ActivityDao,
    private val subtaskDao: SubtaskDao,
    private val reminderDao: ReminderDao,
    private val subjectDao: SubjectDao,
    private val transactions: TransactionRunner,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) {
    fun observeSummaries(): Flow<List<ActivitySummary>> =
        combine(activityDao.observeAll(), subtaskDao.observeCounts()) { activities, counts ->
            activities.toSummaries(counts)
        }

    fun observeSummariesBySubject(subjectId: String): Flow<List<ActivitySummary>> =
        combine(activityDao.observeBySubject(subjectId), subtaskDao.observeCounts()) { activities, counts ->
            activities.toSummaries(counts)
        }
    suspend fun get(id: String): Activity? = activityDao.getDetails(id)?.toDomain()

    /** Creates the activity when the draft has no id, otherwise edits the existing one. */
    suspend fun save(draft: ActivityDraft): SaveActivityResult {
        draft.validate()?.let { return SaveActivityResult.Invalid(it) }
        draft.subjectId?.let { subjectId ->
            if (subjectDao.getById(subjectId) == null) {
                return SaveActivityResult.Invalid(ActivityError.SUBJECT_NOT_FOUND)
            }
        }
        val existing = draft.id?.let { activityDao.getById(it) }
        if (draft.id != null && existing == null) {
            return SaveActivityResult.Invalid(ActivityError.ACTIVITY_NOT_FOUND)
        }

        val now = clock.millis()
        val id = existing?.id ?: UUID.randomUUID().toString()
        val deadlineChanged = existing == null || existing.deadline() != draft.deadline
        val base = existing ?: ActivityEntity(
            id = id,
            subjectId = null,
            type = draft.type,
            title = "",
            createdAtMs = now,
            updatedAtMs = now,
        )
        val entity = base.copy(
            subjectId = draft.subjectId,
            type = draft.type,
            customTypeLabel = draft.customTypeLabel
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.takeIf { draft.type == ActivityType.OTHER },
            title = draft.title.trim(),
            description = draft.description.trim(),
            notes = draft.notes.trim(),
            priority = draft.priority,
            updatedAtMs = now,
        ).withDeadline(draft.deadline)

        val subtasks = draft.subtasks
            .map { it.copy(title = it.title.trim()) }
            .filter { it.title.isNotEmpty() }
            .mapIndexed { index, subtask ->
                SubtaskEntity(
                    id = subtask.id,
                    activityId = id,
                    title = subtask.title,
                    isDone = subtask.isDone,
                    position = index,
                )
            }
        val reminders = draft.reminders.map { it.toEntity(id) }

        transactions.run {
            activityDao.upsert(entity)
            subtaskDao.deleteForActivity(id)
            subtaskDao.upsertAll(subtasks)
            reminderDao.deleteForActivity(id)
            reminderDao.upsertAll(reminders)
        }

        scheduler.reschedule(id)
        return SaveActivityResult.Saved(id, deadlineChanged)
    }

    /** Completing cancels future reminders; reopening schedules them again. */
    suspend fun setCompleted(id: String, completed: Boolean) {
        val now = clock.millis()
        activityDao.setCompleted(
            id = id,
            completed = completed,
            completedAtMs = if (completed) now else null,
            updatedAtMs = now,
        )
        if (completed) scheduler.cancel(id) else scheduler.reschedule(id)
    }

    suspend fun setSubtaskDone(subtaskId: String, done: Boolean) {
        subtaskDao.setDone(subtaskId, done)
    }

    suspend fun delete(id: String) {
        activityDao.deleteById(id)
        scheduler.cancel(id)
    }

    private fun List<ActivityRow>.toSummaries(counts: List<SubtaskCount>): List<ActivitySummary> {
        val byActivity = counts.associateBy { it.activityId }
        return map { entity ->
            val count = byActivity[entity.id]
            entity.toSummary(subtasksTotal = count?.total ?: 0, subtasksDone = count?.done ?: 0)
        }
    }
}