package com.itera.app.domain.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * Clock backed by the device. Unlike Clock.systemDefaultZone() it reads the
 * device zone on every call, so a zone change is picked up without restarting.
 */
class DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}