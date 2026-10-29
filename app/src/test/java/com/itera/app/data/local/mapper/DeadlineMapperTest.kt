package com.itera.app.data.local.mapper

import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.DeadlineKind
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.resolveLocalDeadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DeadlineMapperTest {

    private val lima = ZoneId.of("America/Lima")

    private fun baseEntity() = ActivityEntity(
        id = "a1",
        subjectId = null,
        type = ActivityType.TASK,
        title = "Test",
        createdAtMs = 0L,
        updatedAtMs = 0L,
    )

    @Test
    fun an_activity_without_deadline_round_trips() {
        val entity = baseEntity().withDeadline(Deadline.None)

        assertEquals(Deadline.None, entity.deadline())
        assertNull(entity.dueEffectiveAtMs)
        assertNull(entity.dueZoneId)
    }

    @Test
    fun an_exact_deadline_round_trips_and_keeps_its_reference_zone() {
        val exact = resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline

        val entity = baseEntity().withDeadline(exact)

        assertEquals(exact, entity.deadline())
        assertEquals(DeadlineKind.EXACT, entity.dueKind)
        assertEquals("America/Lima", entity.dueZoneId)
        assertEquals(exact.instant.toEpochMilli(), entity.dueEffectiveAtMs)
    }

    @Test
    fun a_date_only_deadline_is_effective_from_the_start_of_the_next_day() {
        val dateOnly = Deadline.DateOnly(LocalDate.of(2026, 10, 30), lima)

        val entity = baseEntity().withDeadline(dateOnly)

        assertEquals(dateOnly, entity.deadline())
        assertEquals(DeadlineKind.DATE_ONLY, entity.dueKind)
        assertNull(entity.dueAtUtcMs)
        assertEquals(
            Instant.parse("2026-10-31T05:00:00Z").toEpochMilli(),
            entity.dueEffectiveAtMs,
        )
    }

    @Test
    fun replacing_an_exact_deadline_with_none_clears_every_column() {
        val exact = resolveLocalDeadline(LocalDateTime.of(2026, 10, 28, 23, 59), lima).deadline

        val entity = baseEntity().withDeadline(exact).withDeadline(Deadline.None)

        assertEquals(DeadlineKind.NONE, entity.dueKind)
        assertNull(entity.dueAtUtcMs)
        assertNull(entity.dueLocalEpochDay)
        assertNull(entity.dueZoneId)
        assertNull(entity.dueEffectiveAtMs)
    }

    @Test
    fun inconsistent_columns_fail_with_a_clear_error() {
        val broken = baseEntity().copy(dueKind = DeadlineKind.EXACT, dueAtUtcMs = null)

        assertThrows(IllegalStateException::class.java) { broken.deadline() }
    }
}