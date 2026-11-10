package com.itera.app.domain.time

import java.time.Instant

/** Milliseconds from [now] until the next minute starts; a full minute if [now] is exactly on one. */
fun millisUntilNextMinute(now: Instant): Long = 60_000L - (now.toEpochMilli() % 60_000L)