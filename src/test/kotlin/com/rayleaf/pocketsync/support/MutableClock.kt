package com.rayleaf.pocketsync.support

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration

/**
 * A clock that only moves when a test tells it to.
 */
class MutableClock(var now: Long = 1_800_000_000_000) : Clock() {

    fun advance(duration: Duration) {
        now += duration.inWholeMilliseconds
    }

    override fun instant(): Instant = Instant.ofEpochMilli(now)

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
