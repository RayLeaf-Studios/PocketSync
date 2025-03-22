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
data class HybridLogicalClock(val physicalTime: Long, val logicalCounter: Int = 0) : Comparable<HybridLogicalClock> {
    override fun compareTo(other: HybridLogicalClock): Int {
        val physicalComparison = this.physicalTime.compareTo(other.physicalTime)

        return when {
            physicalComparison != 0 -> physicalComparison
            else -> this.logicalCounter.compareTo(other.logicalCounter)
        }
    }

    companion object {
        fun now(): HybridLogicalClock = HybridLogicalClock(System.currentTimeMillis())
    }
}
