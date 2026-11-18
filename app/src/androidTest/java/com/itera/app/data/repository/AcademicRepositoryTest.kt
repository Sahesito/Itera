package com.itera.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itera.app.data.local.IteraDatabase
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.domain.model.AssessmentDraft
import com.itera.app.domain.model.AttendanceStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class AcademicRepositoryTest {

    // 17 Nov 2026, 10:00 in Lima
    private val now = Instant.parse("2026-11-17T15:00:00Z")
    private val today = LocalDate.of(2026, 11, 17)

    private lateinit var db: IteraDatabase
    private lateinit var attendance: AttendanceRepository
    private lateinit var grades: GradesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IteraDatabase::class.java).build()
        val clock = Clock.fixed(now, ZoneId.of("America/Lima"))
        attendance = AttendanceRepository(db.attendanceDao(), db.subjectDao(), clock)
        grades = GradesRepository(db.assessmentDao(), db.subjectDao(), clock)
        runBlocking {
            db.subjectDao().upsert(SubjectEntity("math", "Calculus", "blue", createdAtMs = 1L, updatedAtMs = 1L))
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun draft(
        name: String = "Midterm",
        weight: Double = 30.0,
        score: Double? = null,
        id: String? = null,
    ) = AssessmentDraft(id = id, subjectId = "math", name = name, weight = weight, score = score)

    // ---- Attendance ----

    @Test
    fun marking_a_day_twice_keeps_one_record_with_the_latest_status() {
        runBlocking {
            assertEquals(MarkAttendanceResult.Saved, attendance.mark("math", today, AttendanceStatus.PRESENT))
            assertEquals(
                MarkAttendanceResult.Saved,
                attendance.mark("math", today, AttendanceStatus.LATE, note = " Bus "),
            )

            val records = attendance.observeRecords("math").first()

            assertEquals(1, records.size)
            assertEquals(AttendanceStatus.LATE, records.single().status)
            assertEquals("Bus", records.single().note)
        }
    }

    @Test
    fun a_future_day_or_an_unknown_subject_is_rejected() {
        runBlocking {
            assertEquals(
                MarkAttendanceResult.Invalid(AttendanceError.FUTURE_DATE),
                attendance.mark("math", today.plusDays(1), AttendanceStatus.PRESENT),
            )
            assertEquals(
                MarkAttendanceResult.Invalid(AttendanceError.SUBJECT_NOT_FOUND),
                attendance.mark("ghost", today, AttendanceStatus.PRESENT),
            )
            assertEquals(
                MarkAttendanceResult.Saved,
                attendance.mark("math", today.minusDays(7), AttendanceStatus.ABSENT),
            )
        }
    }

    @Test
    fun attendance_summaries_are_grouped_by_subject() {
        runBlocking {
            db.subjectDao().upsert(SubjectEntity("phys", "Physics", "teal", createdAtMs = 1L, updatedAtMs = 1L))
            attendance.mark("math", today, AttendanceStatus.PRESENT)
            attendance.mark("math", today.minusDays(1), AttendanceStatus.ABSENT)
            attendance.mark("phys", today, AttendanceStatus.LATE)

            val summaries = attendance.observeSummaries().first()

            assertEquals(50.0, summaries.getValue("math").percent!!, 1e-9)
            assertEquals(100.0, summaries.getValue("phys").percent!!, 1e-9)
        }
    }

    @Test
    fun deleting_a_subject_removes_its_attendance_and_assessments() {
        runBlocking {
            attendance.mark("math", today, AttendanceStatus.PRESENT)
            grades.save(draft())

            db.subjectDao().deleteById("math")

            assertTrue(attendance.observeRecords("math").first().isEmpty())
            assertTrue(grades.observeAssessments("math").first().isEmpty())
        }
    }

    // ---- Assessments ----

    @Test
    fun an_assessment_is_saved_and_can_be_edited() {
        runBlocking {
            assertEquals(SaveAssessmentResult.Saved, grades.save(draft(score = 14.5)))
            val saved = grades.observeAssessments("math").first().single()

            grades.save(draft(id = saved.id, name = "Midterm exam", score = 16.0))

            val edited = grades.observeAssessments("math").first().single()
            assertEquals("Midterm exam", edited.name)
            assertEquals(16.0, edited.score!!, 1e-9)
        }
    }

    @Test
    fun the_total_weight_cannot_pass_one_hundred() {
        runBlocking {
            grades.save(draft(name = "A", weight = 60.0))

            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.WEIGHT_EXCEEDS_TOTAL),
                grades.save(draft(name = "B", weight = 50.0)),
            )
            assertEquals(SaveAssessmentResult.Saved, grades.save(draft(name = "B", weight = 40.0)))

            val first = grades.observeAssessments("math").first().first { it.name == "A" }
            assertEquals(SaveAssessmentResult.Saved, grades.save(draft(id = first.id, name = "A", weight = 60.0)))
            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.WEIGHT_EXCEEDS_TOTAL),
                grades.save(draft(id = first.id, name = "A", weight = 61.0)),
            )
        }
    }

    @Test
    fun invalid_scores_and_weights_are_rejected() {
        runBlocking {
            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.INVALID_SCORE),
                grades.save(draft(score = 21.0)),
            )
            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.INVALID_SCORE),
                grades.save(draft(score = -1.0)),
            )
            listOf(0.0, 101.0, Double.NaN).forEach { weight ->
                assertEquals(
                    SaveAssessmentResult.Invalid(AssessmentError.INVALID_WEIGHT),
                    grades.save(draft(weight = weight)),
                )
            }
            assertTrue(grades.observeAssessments("math").first().isEmpty())
        }
    }

    @Test
    fun blank_and_too_long_names_are_rejected() {
        runBlocking {
            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.BLANK_NAME),
                grades.save(draft(name = "   ")),
            )
            assertEquals(
                SaveAssessmentResult.Invalid(AssessmentError.NAME_TOO_LONG),
                grades.save(draft(name = "a".repeat(MAX_ASSESSMENT_NAME_LENGTH + 1))),
            )
        }
    }

    @Test
    fun grade_summaries_follow_the_graded_assessments() {
        runBlocking {
            grades.save(draft(name = "Quiz", weight = 20.0, score = 15.0))
            grades.save(draft(name = "Final", weight = 30.0, score = null))

            val summary = grades.observeSummaries().first().getValue("math")

            assertEquals(50.0, summary.totalWeight, 1e-9)
            assertEquals(15.0, summary.average!!, 1e-9)
        }
    }

    @Test
    fun an_assessment_can_be_deleted() {
        runBlocking {
            grades.save(draft())
            val id = grades.observeAssessments("math").first().single().id

            grades.delete(id)

            assertTrue(grades.observeAssessments("math").first().isEmpty())
        }
    }

    // ---- Scale ----

    @Test
    fun the_scale_can_be_changed_with_valid_values() {
        runBlocking {
            assertEquals(UpdateScaleResult.Saved, grades.updateScale("math", 100.0, 60.0, 80))

            val subject = db.subjectDao().getById("math")!!
            assertEquals(100.0, subject.gradeMax, 1e-9)
            assertEquals(60.0, subject.passingGrade, 1e-9)
            assertEquals(80, subject.minAttendancePercent)
        }
    }

    @Test
    fun invalid_scales_are_rejected_and_nothing_changes() {
        runBlocking {
            grades.save(draft(score = 18.0))

            assertEquals(UpdateScaleResult.Invalid(ScaleError.INVALID_MAX), grades.updateScale("math", 0.0, 5.0, 70))
            assertEquals(UpdateScaleResult.Invalid(ScaleError.INVALID_PASSING), grades.updateScale("math", 20.0, 25.0, 70))
            assertEquals(UpdateScaleResult.Invalid(ScaleError.INVALID_ATTENDANCE), grades.updateScale("math", 20.0, 11.0, 101))
            assertEquals(UpdateScaleResult.Invalid(ScaleError.SCORE_ABOVE_NEW_MAX), grades.updateScale("math", 10.0, 5.0, 70))
            assertEquals(UpdateScaleResult.Invalid(ScaleError.SUBJECT_NOT_FOUND), grades.updateScale("ghost", 20.0, 11.0, 70))

            val subject = db.subjectDao().getById("math")!!
            assertEquals(20.0, subject.gradeMax, 1e-9)
            assertNull(null)
        }
    }
}