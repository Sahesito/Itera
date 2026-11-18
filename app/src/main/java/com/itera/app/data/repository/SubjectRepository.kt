package com.itera.app.data.repository

import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.domain.model.Subject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

const val MAX_SUBJECT_NAME_LENGTH = 60

enum class SubjectError { BLANK_NAME, NAME_TOO_LONG, DUPLICATE_NAME }

sealed interface SaveSubjectResult {
    data object Saved : SaveSubjectResult
    data class Invalid(val error: SubjectError) : SaveSubjectResult
}

@Singleton
class SubjectRepository @Inject constructor(
    private val dao: SubjectDao,
    private val clock: Clock,
) {
    val activeSubjects: Flow<List<Subject>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    val archivedSubjects: Flow<List<Subject>> =
        dao.observeArchived().map { list -> list.map { it.toDomain() } }

    /** Creates a subject when [id] is null, otherwise edits the existing one. */
    suspend fun save(id: String?, name: String, colorId: String): SaveSubjectResult {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return SaveSubjectResult.Invalid(SubjectError.BLANK_NAME)
        if (cleanName.length > MAX_SUBJECT_NAME_LENGTH) {
            return SaveSubjectResult.Invalid(SubjectError.NAME_TOO_LONG)
        }
        if (dao.countByName(cleanName, excludeId = id.orEmpty()) > 0) {
            return SaveSubjectResult.Invalid(SubjectError.DUPLICATE_NAME)
        }

        val now = clock.millis()
        val existing = id?.let { dao.getById(it) }
        val entity = existing?.copy(name = cleanName, colorId = colorId, updatedAtMs = now)
            ?: SubjectEntity(
                id = id ?: UUID.randomUUID().toString(),
                name = cleanName,
                colorId = colorId,
                createdAtMs = now,
                updatedAtMs = now,
            )
        dao.upsert(entity)
        return SaveSubjectResult.Saved
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        dao.setArchived(id, archived, clock.millis())
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}

private fun SubjectEntity.toDomain() = Subject(
    id = id,
    name = name,
    colorId = colorId,
    isArchived = isArchived,
    gradeMax = gradeMax,
    passingGrade = passingGrade,
    minAttendancePercent = minAttendancePercent,
)