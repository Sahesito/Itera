package com.itera.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itera.app.data.local.IteraDatabase
import com.itera.app.data.local.RoomTransactionRunner
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.domain.model.ActivityDraft
import com.itera.app.domain.model.ActivityError
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.model.Subtask
import com.itera.app.domain.model.toDraft
import com.itera.app.domain.reminders.ReminderScheduler
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private class RecordingScheduler : ReminderScheduler {
    val rescheduled = mutableListOf<String>()
    val cancelled = mutableListOf<String>()

    override suspend fun reschedule(activityId: String) {
        rescheduled += activityId
    }

    override suspend fun cancel(activityId: String) {
        cancelled += activityId
    }
}

@RunWith(AndroidJUnit4::class)
class ActivityRepositoryTest {

    private val lima = ZoneId.of("America/Lima")
    private val t0 = Instant.parse("2026-10-29T15:00:00Z")
    private val t1 = t0.plus(Duration.ofMinutes(5))

    private lateinit var db: IteraDatabase
    private lateinit var scheduler: RecordingScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IteraDatabase::class.java).build()
        scheduler = RecordingScheduler()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun repository(now: Instant = t0) = ActivityRepository(
        activityDao = db.activityDao(),
        subtaskDao = db.subtaskDao(),
        reminderDao = db.reminderDao(),
        subjectDao = db.subjectDao(),
        transactions = RoomTransactionRunner(db),
        scheduler = scheduler,
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )

    private fun exact(day: Int, hour: Int, minute: Int): Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, day, hour, minute), lima).deadline

    private fun fullDraft() = ActivityDraft(
        type = ActivityType.GROUP_PROJECT,
        title = "  Final project  ",
        description = "Build the app",
        notes = "Meet on Friday",
        priority = Priority.HIGH,
        deadline = exact(28, 23, 59),
        subtasks = listOf(Subtask("s1", "Outline"), Subtask("s2", "   ")),
        reminders = listOf(
            ReminderRule.BeforeDeadline("r1", 60),
            ReminderRule.DayBeforeAt("r2", LocalTime.of(21, 0)),
        ),
    )

    private suspend fun createFull(repository: ActivityRepository): String =
        (repository.save(fullDraft()) as SaveActivityResult.Saved).id

    @Test
    fun creating_an_activity_stores_every_field() {
        runBlocking {
            val repository = repository()

            val result = repository.save(fullDraft())

            assertTrue(result is SaveActivityResult.Saved)
            val saved = result as SaveActivityResult.Saved
            assertTrue(saved.deadlineChanged)
            val loaded = repository.get(saved.id)!!
            assertEquals("Final project", loaded.title)
            assertEquals(ActivityType.GROUP_PROJECT, loaded.type)
            assertEquals(Priority.HIGH, loaded.priority)
            assertEquals(exact(28, 23, 59), loaded.deadline)
            assertEquals(listOf("Outline"), loaded.subtasks.map { it.title })
            assertEquals(setOf("r1", "r2"), loaded.reminders.map { it.id }.toSet())
            assertEquals(t0, loaded.createdAt)
            assertFalse(loaded.isCompleted)
        }
    }

    @Test
    fun a_blank_title_is_rejected_and_nothing_is_saved() {
        runBlocking {
            val repository = repository()

            val result = repository.save(ActivityDraft(title = "  "))

            assertEquals(SaveActivityResult.Invalid(ActivityError.BLANK_TITLE), result)
            assertTrue(repository.observeSummaries().first().isEmpty())
        }
    }

    @Test
    fun editing_keeps_the_creation_time_and_the_deadline_when_it_is_not_touched() {
        runBlocking {
            val id = createFull(repository(t0))

            val later = repository(t1)
            val current = later.get(id)!!
            val result = later.save(current.toDraft().copy(title = "New title"))

            assertEquals(SaveActivityResult.Saved(id, deadlineChanged = false), result)
            val edited = later.get(id)!!
            assertEquals("New title", edited.title)
            assertEquals(t0, edited.createdAt)
            assertEquals(t1, edited.updatedAt)
            assertEquals(exact(28, 23, 59), edited.deadline)
        }
    }

    @Test
    fun changing_the_deadline_is_reported_and_asks_for_a_reschedule() {
        runBlocking {
            val repository = repository()
            val id = createFull(repository)

            val current = repository.get(id)!!
            val result = repository.save(current.toDraft().copy(deadline = exact(30, 8, 30)))

            assertEquals(SaveActivityResult.Saved(id, deadlineChanged = true), result)
            assertEquals(listOf(id, id), scheduler.rescheduled)
            assertEquals(exact(30, 8, 30), repository.get(id)!!.deadline)
        }
    }

    @Test
    fun saving_the_same_data_twice_does_not_duplicate_subtasks_or_reminders() {
        runBlocking {
            val repository = repository()
            val id = createFull(repository)

            val draft = repository.get(id)!!.toDraft()
            repository.save(draft)
            repository.save(draft)

            val loaded = repository.get(id)!!
            assertEquals(1, loaded.subtasks.size)
            assertEquals(2, loaded.reminders.size)
            assertEquals(setOf("r1", "r2"), loaded.reminders.map { it.id }.toSet())
        }
    }

    @Test
    fun subtasks_keep_their_order_and_are_replaced_on_edit() {
        runBlocking {
            val repository = repository()
            val created = repository.save(
                ActivityDraft(
                    title = "Study",
                    subtasks = listOf(Subtask("a", "A"), Subtask("b", "B"), Subtask("c", "C")),
                ),
            ) as SaveActivityResult.Saved

            val current = repository.get(created.id)!!
            repository.save(
                current.toDraft().copy(subtasks = listOf(Subtask("c", "C"), Subtask("a", "A"))),
            )

            assertEquals(listOf("C", "A"), repository.get(created.id)!!.subtasks.map { it.title })
        }
    }

    @Test
    fun completing_cancels_reminders_and_reopening_schedules_them_again() {
        runBlocking {
            val repository = repository()
            val id = createFull(repository)

            repository.setCompleted(id, completed = true)
            val done = repository.get(id)!!
            assertTrue(done.isCompleted)
            assertEquals(t0, done.completedAt)
            assertEquals(exact(28, 23, 59), done.deadline)
            assertEquals(listOf(id), scheduler.cancelled)

            repository.setCompleted(id, completed = false)
            val reopened = repository.get(id)!!
            assertFalse(reopened.isCompleted)
            assertNull(reopened.completedAt)
            assertEquals(listOf(id, id), scheduler.rescheduled)
        }
    }

    @Test
    fun editing_a_completed_activity_keeps_it_completed() {
        runBlocking {
            val repository = repository()
            val id = createFull(repository)
            repository.setCompleted(id, completed = true)

            repository.save(repository.get(id)!!.toDraft().copy(notes = "Done early"))

            val loaded = repository.get(id)!!
            assertTrue(loaded.isCompleted)
            assertEquals("Done early", loaded.notes)
        }
    }

    @Test
    fun deleting_removes_the_activity_and_cancels_its_reminders() {
        runBlocking {
            val repository = repository()
            val id = createFull(repository)

            repository.delete(id)

            assertNull(repository.get(id))
            assertEquals(listOf(id), scheduler.cancelled)
        }
    }

    @Test
    fun reminders_without_a_deadline_are_rejected() {
        runBlocking {
            val result = repository().save(
                ActivityDraft(
                    title = "Read",
                    reminders = listOf(ReminderRule.BeforeDeadline("r1", 60)),
                ),
            )

            assertEquals(
                SaveActivityResult.Invalid(ActivityError.REMINDERS_NEED_DEADLINE),
                result,
            )
        }
    }

    @Test
    fun a_date_only_deadline_accepts_day_before_reminders_but_not_minutes_before() {
        runBlocking {
            val repository = repository()
            val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

            val minutes = repository.save(
                ActivityDraft(
                    title = "Essay",
                    deadline = dateOnly,
                    reminders = listOf(ReminderRule.BeforeDeadline("r1", 60)),
                ),
            )
            val dayBefore = repository.save(
                ActivityDraft(
                    title = "Essay",
                    deadline = dateOnly,
                    reminders = listOf(ReminderRule.DayBeforeAt("r2", LocalTime.of(21, 0))),
                ),
            )

            assertEquals(
                SaveActivityResult.Invalid(ActivityError.REMINDER_NEEDS_EXACT_TIME),
                minutes,
            )
            assertTrue(dayBefore is SaveActivityResult.Saved)
        }
    }

    @Test
    fun an_unknown_subject_is_rejected() {
        runBlocking {
            val result = repository().save(ActivityDraft(title = "Read", subjectId = "missing"))

            assertEquals(SaveActivityResult.Invalid(ActivityError.SUBJECT_NOT_FOUND), result)
        }
    }

    @Test
    fun editing_an_unknown_activity_is_rejected() {
        runBlocking {
            val result = repository().save(ActivityDraft(id = "ghost", title = "Read"))

            assertEquals(SaveActivityResult.Invalid(ActivityError.ACTIVITY_NOT_FOUND), result)
        }
    }

    @Test
    fun an_activity_can_belong_to_an_existing_subject() {
        runBlocking {
            db.subjectDao().upsert(
                SubjectEntity("math", "Calculus", "blue", createdAtMs = 1L, updatedAtMs = 1L),
            )
            val repository = repository()

            val saved = repository.save(ActivityDraft(title = "Problem set", subjectId = "math"))

            val id = (saved as SaveActivityResult.Saved).id
            assertEquals("math", repository.get(id)!!.subjectId)
            assertEquals(1, repository.observeSummariesBySubject("math").first().size)
        }
    }
}