package com.itera.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.ActivityMaterialCrossRef
import com.itera.app.data.local.entity.DeadlineKind
import com.itera.app.data.local.entity.MaterialEntity
import com.itera.app.data.local.entity.ReminderEntity
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.data.local.entity.SubtaskEntity
import com.itera.app.data.local.mapper.deadline
import com.itera.app.data.local.mapper.withDeadline
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.MaterialKind
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderKind
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.localDateTime
import com.itera.app.domain.time.resolveLocalDeadline
import com.itera.app.domain.time.withLocalDate
import com.itera.app.domain.time.withLocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class IteraDatabaseTest {

    private val lima = ZoneId.of("America/Lima")
    private lateinit var db: IteraDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IteraDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private fun exact(day: Int, hour: Int, minute: Int): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, day, hour, minute), lima).deadline

    private fun activity(id: String, title: String = "Title", subjectId: String? = null) =
        ActivityEntity(
            id = id,
            subjectId = subjectId,
            type = ActivityType.TASK,
            title = title,
            createdAtMs = 1_000L,
            updatedAtMs = 1_000L,
        )

    private fun subject(id: String) = SubjectEntity(
        id = id,
        name = "Calculus",
        colorId = "blue",
        createdAtMs = 1_000L,
        updatedAtMs = 1_000L,
    )

    @Test
    fun an_activity_with_an_exact_deadline_is_saved_and_read_back() {
        runBlocking {
            val deadline = exact(day = 28, hour = 23, minute = 59)
            db.activityDao().upsert(activity("a1").withDeadline(deadline))

            val stored = db.activityDao().getById("a1")!!

            assertEquals(deadline, stored.deadline())
            assertEquals(DeadlineKind.EXACT, stored.dueKind)
            assertEquals(deadline.instant.toEpochMilli(), stored.dueEffectiveAtMs)
        }
    }

    @Test
    fun an_activity_without_deadline_stays_without_any_time() {
        runBlocking {
            db.activityDao().upsert(activity("a1").withDeadline(Deadline.None))

            val stored = db.activityDao().getById("a1")!!

            assertEquals(Deadline.None, stored.deadline())
            assertNull(stored.dueEffectiveAtMs)
        }
    }

    @Test
    fun editing_only_the_date_leaves_everything_else_untouched() {
        runBlocking {
            val original = activity("a1", "Project")
                .copy(priority = Priority.HIGH, notes = "Bring laptop")
                .withDeadline(exact(day = 28, hour = 23, minute = 59))
            db.activityDao().upsert(original)

            val stored = db.activityDao().getById("a1")!!
            val moved = (stored.deadline() as Deadline.Exact)
                .withLocalDate(LocalDate.of(2026, 11, 2)).deadline
            db.activityDao().upsert(stored.withDeadline(moved))

            val result = db.activityDao().getById("a1")!!
            assertEquals("Project", result.title)
            assertEquals(Priority.HIGH, result.priority)
            assertEquals("Bring laptop", result.notes)
            assertEquals(
                LocalDateTime.of(2026, 11, 2, 23, 59),
                (result.deadline() as Deadline.Exact).localDateTime(),
            )
        }
    }

    @Test
    fun editing_only_the_time_keeps_the_date_and_the_selected_minutes() {
        runBlocking {
            db.activityDao().upsert(
                activity("a1").withDeadline(exact(day = 30, hour = 8, minute = 30)),
            )

            val stored = db.activityDao().getById("a1")!!
            val moved = (stored.deadline() as Deadline.Exact)
                .withLocalTime(LocalTime.of(17, 43)).deadline
            db.activityDao().upsert(stored.withDeadline(moved))

            val result = db.activityDao().getById("a1")!!
            assertEquals(
                LocalDateTime.of(2026, 10, 30, 17, 43),
                (result.deadline() as Deadline.Exact).localDateTime(),
            )
        }
    }

    @Test
    fun activities_are_ordered_by_deadline_with_undated_ones_last() {
        runBlocking {
            val dao = db.activityDao()
            dao.upsert(activity("none").withDeadline(Deadline.None))
            dao.upsert(
                activity("dateOnly").withDeadline(
                    Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima),
                ),
            )
            dao.upsert(activity("night").withDeadline(exact(day = 30, hour = 23, minute = 59)))
            dao.upsert(activity("morning").withDeadline(exact(day = 30, hour = 8, minute = 30)))
            dao.upsert(activity("earlier").withDeadline(exact(day = 29, hour = 10, minute = 0)))

            val order = dao.observeAll().first().map { it.id }

            assertEquals(listOf("earlier", "morning", "night", "dateOnly", "none"), order)
        }
    }

    @Test
    fun completing_and_reactivating_an_activity() {
        runBlocking {
            val dao = db.activityDao()
            dao.upsert(activity("a1").withDeadline(exact(day = 28, hour = 23, minute = 59)))

            dao.setCompleted("a1", completed = true, completedAtMs = 5_000L, updatedAtMs = 5_000L)
            val done = dao.getById("a1")!!
            assertTrue(done.isCompleted)
            assertEquals(5_000L, done.completedAtMs)
            assertEquals(DeadlineKind.EXACT, done.dueKind)

            dao.setCompleted("a1", completed = false, completedAtMs = null, updatedAtMs = 6_000L)
            val reopened = dao.getById("a1")!!
            assertEquals(false, reopened.isCompleted)
            assertNull(reopened.completedAtMs)
        }
    }

    @Test
    fun the_pending_list_excludes_completed_activities() {
        runBlocking {
            val dao = db.activityDao()
            dao.upsert(activity("open").withDeadline(exact(day = 28, hour = 23, minute = 59)))
            dao.upsert(activity("done").withDeadline(exact(day = 27, hour = 10, minute = 0)))
            dao.setCompleted("done", completed = true, completedAtMs = 5_000L, updatedAtMs = 5_000L)

            val pending = dao.observePending().first().map { it.id }

            assertEquals(listOf("open"), pending)
        }
    }

    @Test
    fun an_activity_is_loaded_with_its_subtasks_reminders_and_materials() {
        runBlocking {
            db.activityDao().upsert(activity("a1"))
            db.subtaskDao().upsertAll(
                listOf(
                    SubtaskEntity("s1", "a1", "Read chapter", position = 0),
                    SubtaskEntity("s2", "a1", "Solve exercises", position = 1),
                ),
            )
            db.reminderDao().upsertAll(
                listOf(
                    ReminderEntity("r1", "a1", ReminderKind.BEFORE_DEADLINE, offsetMinutes = 60),
                    ReminderEntity("r2", "a1", ReminderKind.DAY_BEFORE_AT, timeOfDayMinutes = 1260),
                ),
            )
            db.materialDao().upsert(
                MaterialEntity("m1", null, "Course notes", MaterialKind.LINK, "https://example.com", createdAtMs = 1_000L),
            )
            db.materialDao().link(ActivityMaterialCrossRef("a1", "m1"))

            val details = db.activityDao().getDetails("a1")!!

            assertEquals(setOf("Read chapter", "Solve exercises"), details.subtasks.map { it.title }.toSet())
            assertEquals(2, details.reminders.size)
            assertEquals(listOf("Course notes"), details.materials.map { it.title })
        }
    }

    @Test
    fun reminders_are_stored_as_rules() {
        runBlocking {
            db.activityDao().upsert(activity("a1"))
            db.reminderDao().upsertAll(
                listOf(
                    ReminderEntity("r1", "a1", ReminderKind.BEFORE_DEADLINE, offsetMinutes = 30),
                    ReminderEntity("r2", "a1", ReminderKind.DAY_BEFORE_AT, timeOfDayMinutes = 1260),
                ),
            )

            val rules = db.reminderDao().getForActivity("a1").associateBy { it.id }

            assertEquals(30, rules.getValue("r1").offsetMinutes)
            assertNull(rules.getValue("r1").timeOfDayMinutes)
            assertEquals(1260, rules.getValue("r2").timeOfDayMinutes)
            assertNull(rules.getValue("r2").offsetMinutes)
        }
    }

    @Test
    fun deleting_an_activity_removes_its_subtasks_reminders_and_links_but_keeps_the_material() {
        runBlocking {
            db.activityDao().upsert(activity("a1"))
            db.subtaskDao().upsertAll(listOf(SubtaskEntity("s1", "a1", "Task", position = 0)))
            db.reminderDao().upsertAll(
                listOf(ReminderEntity("r1", "a1", ReminderKind.BEFORE_DEADLINE, offsetMinutes = 60)),
            )
            db.materialDao().upsert(
                MaterialEntity("m1", null, "Notes", MaterialKind.NOTE, createdAtMs = 1_000L),
            )
            db.materialDao().link(ActivityMaterialCrossRef("a1", "m1"))

            db.activityDao().deleteById("a1")

            assertTrue(db.subtaskDao().observeFor("a1").first().isEmpty())
            assertTrue(db.reminderDao().getForActivity("a1").isEmpty())
            assertTrue(db.materialDao().observeForActivity("a1").first().isEmpty())
            assertEquals(1, db.materialDao().observeAll().first().size)
        }
    }

    @Test
    fun deleting_a_subject_keeps_its_activities_without_a_subject() {
        runBlocking {
            db.subjectDao().upsert(subject("math"))
            db.activityDao().upsert(activity("a1", subjectId = "math"))

            db.subjectDao().deleteById("math")

            val stored = db.activityDao().getById("a1")
            assertNotNull(stored)
            assertNull(stored!!.subjectId)
        }
    }

    @Test
    fun data_survives_closing_and_reopening_the_database() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "restart-test.db"
        context.deleteDatabase(name)
        val deadline = exact(day = 30, hour = 8, minute = 30)

        val first = Room.databaseBuilder(context, IteraDatabase::class.java, name).build()
        runBlocking { first.activityDao().upsert(activity("a1", "Exam").withDeadline(deadline)) }
        first.close()

        val second = Room.databaseBuilder(context, IteraDatabase::class.java, name).build()
        try {
            val restored = runBlocking { second.activityDao().getById("a1") }!!
            assertEquals("Exam", restored.title)
            assertEquals(deadline, restored.deadline())
        } finally {
            second.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun subject_names_are_compared_ignoring_case_but_not_against_themselves() {
        runBlocking {
            db.subjectDao().upsert(subject("math"))

            assertEquals(1, db.subjectDao().countByName("CALCULUS", excludeId = ""))
            assertEquals(0, db.subjectDao().countByName("calculus", excludeId = "math"))
            assertEquals(0, db.subjectDao().countByName("Physics", excludeId = ""))
        }
    }
}