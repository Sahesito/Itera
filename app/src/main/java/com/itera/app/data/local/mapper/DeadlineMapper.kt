package com.itera.app.data.local.mapper

import com.itera.app.data.local.entity.ActivityEntity
import com.itera.app.data.local.entity.DeadlineKind
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.effectiveInstant
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Reads the deadline stored in the columns. Fails loudly if the columns are inconsistent. */
fun ActivityEntity.deadline(): Deadline = when (dueKind) {
    DeadlineKind.NONE -> Deadline.None
    DeadlineKind.DATE_ONLY -> Deadline.DateOnly(
        date = LocalDate.ofEpochDay(
            checkNotNull(dueLocalEpochDay) { "DATE_ONLY deadline without a date" },
        ),
        zone = ZoneId.of(checkNotNull(dueZoneId) { "DATE_ONLY deadline without a zone" }),
    )
    DeadlineKind.EXACT -> Deadline.Exact(
        instant = Instant.ofEpochMilli(
            checkNotNull(dueAtUtcMs) { "EXACT deadline without an instant" },
        ),
        zone = ZoneId.of(checkNotNull(dueZoneId) { "EXACT deadline without a zone" }),
    )
}

/** Writes every deadline column at once, so they can never disagree with each other. */
fun ActivityEntity.withDeadline(deadline: Deadline): ActivityEntity = when (deadline) {
    Deadline.None -> copy(
        dueKind = DeadlineKind.NONE,
        dueLocalEpochDay = null,
        dueAtUtcMs = null,
        dueZoneId = null,
        dueEffectiveAtMs = null,
    )
    is Deadline.DateOnly -> copy(
        dueKind = DeadlineKind.DATE_ONLY,
        dueLocalEpochDay = deadline.date.toEpochDay(),
        dueAtUtcMs = null,
        dueZoneId = deadline.zone.id,
        dueEffectiveAtMs = deadline.effectiveInstant()?.toEpochMilli(),
    )
    is Deadline.Exact -> copy(
        dueKind = DeadlineKind.EXACT,
        dueLocalEpochDay = null,
        dueAtUtcMs = deadline.instant.toEpochMilli(),
        dueZoneId = deadline.zone.id,
        dueEffectiveAtMs = deadline.instant.toEpochMilli(),
    )
}