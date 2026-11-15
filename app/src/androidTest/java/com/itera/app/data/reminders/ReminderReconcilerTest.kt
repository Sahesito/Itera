package com.itera.app.data.reminders

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itera.app.data.local.IteraDatabase
import com.itera.app.data.local.RoomTransactionRunner
import com.itera.app.data.local.entity.ScheduledReminderEntity
import com.itera.app.data.repository.ActivityRepository
import com.itera.app.data.repository.SaveActivityResult
import com.itera.app.domain.model.ActivityDraft
import com.itera.app.domain.model.ReminderRule
import com.itera.app.domain.model.toDraft
import com.itera.app.domain.reminders.PlannedReminder
import com.itera.app.domain.reminders.ReminderAlarms
import com.itera.app.domain.reminders.ReminderDelivery
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import com.itera.app.domain.reminders.ReminderSettings

private class FakeAlarms : ReminderAlarms {
    val armed = linkedMapOf<String, PlannedReminder>()

    override fun schedule(reminder: PlannedReminder) {
        armed[reminder.reminderId] = reminder
    }

    override fun cancel(reminderId: String) {
        armed.remove(reminderId)
    }
}

private class RecordingDelivery : ReminderDelivery {
    val delivered = mutableListOf<String>()
    val dismissed = mutableListOf<String>()

    override suspend fun deliver(activityId: String, reminderId: String) {
        delivered += reminderId
    }

    override suspend fun dismiss(activityId: String) {
        dismissed += activityId
    }
}

@RunWith(AndroidJUnit4::class)
class ReminderReconcilerTest {

    private val lima = ZoneId.of("America/Lima")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    // 28 Oct 2026, 10:00 in Lima
    private val t0 = Instant.parse("2026-10-28T15:00:00Z")

    // 30 Oct 2026, 08:30 in Lima = 13:30 UTC
    private val deadline: Deadline.Exact =
        resolveLocalDeadline(LocalDateTime.of(2026, 10, 30, 8, 30), lima).deadline

    private lateinit var db: IteraDatabase
    private lateinit var alarms: FakeAlarms
    private lateinit var delivery: RecordingDelivery
    private var switchedOn = true
    private val settings = object : ReminderSettings {
        override suspend fun remindersEnabled(): Boolean = switchedOn
    }
    private class Harness(val repository: ActivityRepository, val reconciler: ReminderReconciler)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IteraDatabase::class.java).build()
        alarms = FakeAlarms()
        delivery = RecordingDelivery()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun harness(now: Instant = t0, zone: ZoneId = lima): Harness {
        val clock = Clock.fixed(now, zone)
        val reconciler = ReminderReconciler(
            db.activityDao(),
            db.scheduledReminderDao(),
            alarms,
            delivery,
            settings,
            clock,
        )
        val repository = ActivityRepository(
            activityDao = db.activityDao(),
            subtaskDao = db.subtaskDao(),
            reminderDao = db.reminderDao(),
            subjectDao = db.subjectDao(),
            transactions = RoomTransactionRunner(db),
            scheduler = AlarmReminderScheduler(reconciler),
            clock = clock,
        )
        return Harness(repository, reconciler)
    }

    private fun draft(
        deadline: Deadline = this.deadline,
        reminders: List<ReminderRule> = listOf(
            ReminderRule.BeforeDeadline("r1", 60),
            ReminderRule.BeforeDeadline("r2", 30),
        ),
    ) = ActivityDraft(title = "Exam", deadline = deadline, reminders = reminders)

    private suspend fun create(repository: ActivityRepository, draft: ActivityDraft = draft()): String =
        (repository.save(draft) as SaveActivityResult.Saved).id

    private suspend fun storedIds(): Set<String> =
        db.scheduledReminderDao().getAll().map { it.reminderId }.toSet()

    @Test
    fun saving_an_activity_arms_one_alarm_per_reminder() {
        runBlocking {
            val harness = harness()

            create(harness.repository)

            assertEquals(setOf("r1", "r2"), alarms.armed.keys)
            assertEquals(Instant.parse("2026-10-30T12:30:00Z"), alarms.armed.getValue("r1").triggerAt)
            assertEquals(Instant.parse("2026-10-30T13:00:00Z"), alarms.armed.getValue("r2").triggerAt)
            assertEquals(setOf("r1", "r2"), storedIds())
        }
    }

    @Test
    fun editing_the_deadline_moves_the_alarms_without_leaving_old_ones() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)
            val newDeadline =
                resolveLocalDeadline(LocalDateTime.of(2026, 10, 31, 8, 30), lima).deadline

            val current = harness.repository.get(id)!!
            harness.repository.save(current.toDraft().copy(deadline = newDeadline))

            assertEquals(2, alarms.armed.size)
            assertEquals(Instant.parse("2026-10-31T12:30:00Z"), alarms.armed.getValue("r1").triggerAt)
            assertEquals(Instant.parse("2026-10-31T13:00:00Z"), alarms.armed.getValue("r2").triggerAt)
            assertEquals(2, db.scheduledReminderDao().getAll().size)
        }
    }

    @Test
    fun saving_the_same_data_twice_does_not_duplicate_alarms() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)

            val draft = harness.repository.get(id)!!.toDraft()
            harness.repository.save(draft)
            harness.repository.save(draft)

            assertEquals(2, alarms.armed.size)
            assertEquals(2, db.scheduledReminderDao().getAll().size)
        }
    }

    @Test
    fun removing_one_reminder_cancels_only_that_alarm() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)

            val current = harness.repository.get(id)!!
            harness.repository.save(
                current.toDraft().copy(reminders = listOf(ReminderRule.BeforeDeadline("r1", 60))),
            )

            assertEquals(setOf("r1"), alarms.armed.keys)
            assertEquals(setOf("r1"), storedIds())
        }
    }

    @Test
    fun completing_cancels_the_alarms_and_reopening_arms_them_again() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)

            harness.repository.setCompleted(id, completed = true)
            assertTrue(alarms.armed.isEmpty())
            assertTrue(storedIds().isEmpty())

            harness.repository.setCompleted(id, completed = false)
            assertEquals(setOf("r1", "r2"), alarms.armed.keys)
        }
    }

    @Test
    fun deleting_the_activity_cancels_its_alarms() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)

            harness.repository.delete(id)

            assertTrue(alarms.armed.isEmpty())
            assertTrue(storedIds().isEmpty())
        }
    }

    @Test
    fun a_reminder_whose_time_has_passed_is_not_armed() {
        runBlocking {
            // 30 Oct 07:45 in Lima: the 60-minute reminder (07:30) is past, the 30-minute one (08:00) is not.
            val harness = harness(now = Instant.parse("2026-10-30T12:45:00Z"))

            create(harness.repository)

            assertEquals(setOf("r2"), alarms.armed.keys)
        }
    }

    @Test
    fun a_full_check_arms_everything_again_after_a_reboot() {
        runBlocking {
            val harness = harness()
            create(harness.repository)

            alarms.armed.clear()
            harness.reconciler.reconcileAll()

            assertEquals(setOf("r1", "r2"), alarms.armed.keys)
        }
    }

    @Test
    fun a_reminder_missed_while_the_phone_was_off_is_delivered_late_exactly_once() {
        runBlocking {
            create(harness().repository)

            val later = harness(now = Instant.parse("2026-10-30T12:45:00Z"))
            later.reconciler.reconcileAll()
            later.reconciler.reconcileAll()

            assertEquals(listOf("r1"), delivery.delivered)
            assertEquals(setOf("r2"), alarms.armed.keys)
            assertEquals(setOf("r2"), storedIds())
        }
    }

    @Test
    fun a_missed_reminder_is_dropped_once_the_deadline_has_passed() {
        runBlocking {
            create(harness().repository)

            harness(now = Instant.parse("2026-10-30T14:00:00Z")).reconciler.reconcileAll()

            assertTrue(delivery.delivered.isEmpty())
            assertTrue(alarms.armed.isEmpty())
            assertTrue(storedIds().isEmpty())
        }
    }

    @Test
    fun a_delivery_can_only_be_claimed_once() {
        runBlocking {
            val dao = db.scheduledReminderDao()
            dao.upsert(ScheduledReminderEntity("r1", "a1", 5L))

            assertEquals(1, dao.delete("r1"))
            assertEquals(0, dao.delete("r1"))
        }
    }

    @Test
    fun a_change_of_device_time_zone_moves_the_day_before_reminder() {
        runBlocking {
            val reminders = listOf(ReminderRule.DayBeforeAt("r3", LocalTime.of(21, 0)))
            create(harness().repository, draft(reminders = reminders))
            // 29 Oct 21:00 in Lima
            assertEquals(Instant.parse("2026-10-30T02:00:00Z"), alarms.armed.getValue("r3").triggerAt)

            harness(zone = tokyo).reconciler.reconcileAll()

            // The deadline falls on 30 Oct in Tokyo, so the reminder is 29 Oct 21:00 in Tokyo.
            assertEquals(Instant.parse("2026-10-29T12:00:00Z"), alarms.armed.getValue("r3").triggerAt)
            assertEquals(1, alarms.armed.size)
        }
    }

    @Test
    fun with_reminders_switched_off_nothing_is_armed_and_everything_armed_is_cancelled() {
        runBlocking {
            val harness = harness()
            create(harness.repository)
            assertEquals(setOf("r1", "r2"), alarms.armed.keys)

            switchedOn = false
            harness.reconciler.reconcileAll()

            assertTrue(alarms.armed.isEmpty())
            assertTrue(storedIds().isEmpty())

            switchedOn = true
            harness.reconciler.reconcileAll()
            assertEquals(setOf("r1", "r2"), alarms.armed.keys)
        }
    }

    @Test
    fun completing_or_deleting_an_activity_dismisses_its_notifications() {
        runBlocking {
            val harness = harness()
            val id = create(harness.repository)

            harness.repository.setCompleted(id, completed = true)
            assertEquals(listOf(id), delivery.dismissed)

            harness.repository.setCompleted(id, completed = false)
            harness.repository.delete(id)
            assertEquals(listOf(id, id), delivery.dismissed)
        }
    }
}