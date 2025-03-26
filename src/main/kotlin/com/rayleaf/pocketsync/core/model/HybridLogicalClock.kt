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
    val logicalCounter: Int = 0
) : Comparable<HybridLogicalClock> {
    override fun compareTo(other: HybridLogicalClock): Int {
        val physicalComparison = this.physicalTime.compareTo(other.physicalTime)
        val logicalComparison = this.logicalCounter.compareTo(other.logicalCounter)

        return when {
            physicalComparison != 0 -> physicalComparison
            logicalComparison != 0 -> logicalComparison
            else -> listOf<Int>(-1, 1).random()
        }
    }

    companion object {
        fun now(): HybridLogicalClock = HybridLogicalClock(System.currentTimeMillis())
    }
}
