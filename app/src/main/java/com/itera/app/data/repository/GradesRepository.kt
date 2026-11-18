package com.itera.app.data.repository

import com.itera.app.data.local.dao.AssessmentDao
import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.entity.AssessmentEntity
import com.itera.app.domain.academic.AssessmentScore
import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.summarizeGrades
import com.itera.app.domain.model.Assessment
import com.itera.app.domain.model.AssessmentDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

const val MAX_ASSESSMENT_NAME_LENGTH = 60
const val MAX_GRADE_SCALE = 1_000.0
private const val WEIGHT_TOLERANCE = 1e-9

enum class AssessmentError {
    BLANK_NAME,
    NAME_TOO_LONG,
    INVALID_WEIGHT,
    WEIGHT_EXCEEDS_TOTAL,
    INVALID_SCORE,
    SUBJECT_NOT_FOUND,
    ASSESSMENT_NOT_FOUND,
}

sealed interface SaveAssessmentResult {
    data object Saved : SaveAssessmentResult
    data class Invalid(val error: AssessmentError) : SaveAssessmentResult
}

enum class ScaleError {
    INVALID_MAX,
    INVALID_PASSING,
    INVALID_ATTENDANCE,
    SCORE_ABOVE_NEW_MAX,
    SUBJECT_NOT_FOUND,
}

sealed interface UpdateScaleResult {
    data object Saved : UpdateScaleResult
    data class Invalid(val error: ScaleError) : UpdateScaleResult
}

@Singleton
class GradesRepository @Inject constructor(
    private val assessmentDao: AssessmentDao,
    private val subjectDao: SubjectDao,
    private val clock: Clock,
) {
    fun observeAssessments(subjectId: String): Flow<List<Assessment>> =
        assessmentDao.observeForSubject(subjectId).map { list -> list.map { it.toDomain() } }

    /** Grade summary of every subject that has assessments, by subject id. */
    fun observeSummaries(): Flow<Map<String, GradeSummary>> =
        assessmentDao.observeAll().map { all ->
            all.groupBy { it.subjectId }
                .mapValues { (_, list) -> summarizeGrades(list.map { AssessmentScore(it.weight, it.score) }) }
        }

    /** Creates the assessment when the draft has no id, otherwise edits the existing one. */
    suspend fun save(draft: AssessmentDraft): SaveAssessmentResult {
        val name = draft.name.trim()
        if (name.isEmpty()) return SaveAssessmentResult.Invalid(AssessmentError.BLANK_NAME)
        if (name.length > MAX_ASSESSMENT_NAME_LENGTH) {
            return SaveAssessmentResult.Invalid(AssessmentError.NAME_TOO_LONG)
        }
        if (!draft.weight.isFinite() || draft.weight <= 0.0 || draft.weight > 100.0) {
            return SaveAssessmentResult.Invalid(AssessmentError.INVALID_WEIGHT)
        }
        val subject = subjectDao.getById(draft.subjectId)
            ?: return SaveAssessmentResult.Invalid(AssessmentError.SUBJECT_NOT_FOUND)

        val score = draft.score
        if (score != null && (!score.isFinite() || score < 0.0 || score > subject.gradeMax)) {
            return SaveAssessmentResult.Invalid(AssessmentError.INVALID_SCORE)
        }

        val existing = draft.id?.let { assessmentDao.getById(it) }
        if (draft.id != null && existing == null) {
            return SaveAssessmentResult.Invalid(AssessmentError.ASSESSMENT_NOT_FOUND)
        }
        val others = assessmentDao.totalWeight(draft.subjectId, excludeId = existing?.id.orEmpty())
        if (others + draft.weight > 100.0 + WEIGHT_TOLERANCE) {
            return SaveAssessmentResult.Invalid(AssessmentError.WEIGHT_EXCEEDS_TOTAL)
        }

        val now = clock.millis()
        assessmentDao.upsert(
            AssessmentEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                subjectId = draft.subjectId,
                name = name,
                weight = draft.weight,
                score = score,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now,
            ),
        )
        return SaveAssessmentResult.Saved
    }

    suspend fun delete(id: String) {
        assessmentDao.deleteById(id)
    }

    /** Changes the grading scale and the attendance minimum of one subject. */
    suspend fun updateScale(
        subjectId: String,
        gradeMax: Double,
        passingGrade: Double,
        minAttendancePercent: Int,
    ): UpdateScaleResult {
        if (!gradeMax.isFinite() || gradeMax <= 0.0 || gradeMax > MAX_GRADE_SCALE) {
            return UpdateScaleResult.Invalid(ScaleError.INVALID_MAX)
        }
        if (!passingGrade.isFinite() || passingGrade <= 0.0 || passingGrade > gradeMax) {
            return UpdateScaleResult.Invalid(ScaleError.INVALID_PASSING)
        }
        if (minAttendancePercent !in 0..100) {
            return UpdateScaleResult.Invalid(ScaleError.INVALID_ATTENDANCE)
        }
        val subject = subjectDao.getById(subjectId)
            ?: return UpdateScaleResult.Invalid(ScaleError.SUBJECT_NOT_FOUND)

        val highest = assessmentDao.highestScore(subjectId)
        if (highest != null && highest > gradeMax) {
            return UpdateScaleResult.Invalid(ScaleError.SCORE_ABOVE_NEW_MAX)
        }

        subjectDao.upsert(
            subject.copy(
                gradeMax = gradeMax,
                passingGrade = passingGrade,
                minAttendancePercent = minAttendancePercent,
                updatedAtMs = clock.millis(),
            ),
        )
        return UpdateScaleResult.Saved
    }
}

private fun AssessmentEntity.toDomain() = Assessment(
    id = id,
    subjectId = subjectId,
    name = name,
    weight = weight,
    score = score,
)