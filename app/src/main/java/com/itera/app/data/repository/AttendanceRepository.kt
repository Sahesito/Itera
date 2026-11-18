package com.itera.app.data.repository

import com.itera.app.data.local.dao.AttendanceDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.entity.AttendanceRecordEntity
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.academic.summarizeAttendance
import com.itera.app.domain.model.AttendanceRecord
import com.itera.app.domain.model.AttendanceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class AttendanceError { SUBJECT_NOT_FOUND, FUTURE_DATE }

sealed interface MarkAttendanceResult {
    data object Saved : MarkAttendanceResult
    data class Invalid(val error: AttendanceError) : MarkAttendanceResult
}

@Singleton
class AttendanceRepository @Inject constructor(
    private val dao: AttendanceDao,
    private val subjectDao: SubjectDao,
    private val clock: Clock,
) {
    fun observeRecords(subjectId: String): Flow<List<AttendanceRecord>> =
        dao.observeForSubject(subjectId).map { list -> list.map { it.toDomain() } }

    /** Attendance summary of every subject that has records, by subject id. */
    fun observeSummaries(): Flow<Map<String, AttendanceSummary>> =
        dao.observeAll().map { records ->
            records.groupBy { it.subjectId }
                .mapValues { (_, list) -> summarizeAttendance(list.map { it.status }) }
        }

    /** Creates the record of that day, or changes it if the day already has one. */
    suspend fun mark(
        subjectId: String,
        date: LocalDate,
        status: AttendanceStatus,
        note: String = "",
    ): MarkAttendanceResult {
        if (subjectDao.getById(subjectId) == null) {
            return MarkAttendanceResult.Invalid(AttendanceError.SUBJECT_NOT_FOUND)
        }
        if (date.isAfter(LocalDate.now(clock))) {
            return MarkAttendanceResult.Invalid(AttendanceError.FUTURE_DATE)
        }

        val now = clock.millis()
        val existing = dao.getForDay(subjectId, date.toEpochDay())
        dao.upsert(
            AttendanceRecordEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                subjectId = subjectId,
                dateEpochDay = date.toEpochDay(),
                status = status,
                note = note.trim(),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now,
            ),
        )
        return MarkAttendanceResult.Saved
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}

private fun AttendanceRecordEntity.toDomain() = AttendanceRecord(
    id = id,
    subjectId = subjectId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    status = status,
    note = note,
)