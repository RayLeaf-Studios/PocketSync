package com.rayleaf.pocketsync.core.model

import kotlinx.serialization.Serializable

/**
 * HybridLogicalClock is a data class that represents a hybrid logical clock.
 * It consists of a physical time (in milliseconds) and a logical counter.
 *
 * @property physicalTime The physical time in milliseconds.
 * @property logicalCounter The logical counter, default is 0.
 */
@Serializable
data class HybridLogicalClock(
    val physicalTime: Long,
    val logicalCounter: Int = 0,
) : Comparable<HybridLogicalClock> {

    /**
     * Compares this HybridLogicalClock with another HybridLogicalClock.
     * The comparison is based on the physical time first, then the logical counter.
     * If both are equal, a random value of -1 or 1 is returned to break the tie.
     *
     * @param other The other HybridLogicalClock to compare with.
     * @return An integer representing the comparison result:
     * - Negative if this clock is less than the other
     * - Positive if this clock is greater than the other
     */
    override fun compareTo(other: HybridLogicalClock): Int {
        val physicalComparison = this.physicalTime.compareTo(other.physicalTime)
        val logicalComparison = this.logicalCounter.compareTo(other.logicalCounter)

        return when {
            physicalComparison != 0 -> physicalComparison
            logicalComparison != 0 -> logicalComparison
            else -> listOf(-1, 1).random()
        }
    }

    companion object {

        /**
         * Creates a new HybridLogicalClock instance with the current system time.
         *
         * @return A HybridLogicalClock instance with the current physical time.
         */
        fun now(): HybridLogicalClock = HybridLogicalClock(System.currentTimeMillis())
    }
}
