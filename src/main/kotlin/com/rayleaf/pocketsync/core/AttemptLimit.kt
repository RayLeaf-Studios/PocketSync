package com.rayleaf.pocketsync.core

import kotlin.time.Duration

/**
 * Limits how many attempts may fail within a period of time.
 *
 * An attempt takes its place before its outcome is known and gives it back if it succeeds. Counting it only
 * after it failed would let any number of attempts through that are made at the same moment.
 *
 * @param max How many attempts may fail per [period].
 * @param period How long a failed attempt counts at most.
 */
class AttemptLimit(private val max: Int, period: Duration) {
    private val periodMillis = period.inWholeMilliseconds
    private var periodStart = 0L
    private var taken = 0

    /**
     * Takes a place for an attempt.
     *
     * @param now The current time in milliseconds.
     * @return 0 if the attempt may be made, otherwise the milliseconds until the next one may be.
     */
    @Synchronized
    fun take(now: Long): Long {
        // Also starts anew if the clock was set back, which would otherwise block for that long.
        if (now - periodStart !in 0 until periodMillis) {
            periodStart = now
            taken = 0
        }
        if (taken >= max) return periodStart + periodMillis - now

        taken++
        return 0
    }

    /** Gives back the place of an attempt that succeeded. */
    @Synchronized
    fun giveBack() {
        if (taken > 0) taken--
    }
}
