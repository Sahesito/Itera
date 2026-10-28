package com.itera.app.domain.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Test clock that only moves when the test says so. */
class MutableClock(
    private var currentInstant: Instant,
    private var currentZone: ZoneId = ZoneId.of("UTC"),
) : Clock() {
    override fun getZone(): ZoneId = currentZone
    override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)
    override fun instant(): Instant = currentInstant

    fun advanceBy(duration: Duration) {
        currentInstant = currentInstant.plus(duration)
    }

    fun setInstant(instant: Instant) {
        currentInstant = instant
    }

    fun setZone(zone: ZoneId) {
        currentZone = zone
    }
}