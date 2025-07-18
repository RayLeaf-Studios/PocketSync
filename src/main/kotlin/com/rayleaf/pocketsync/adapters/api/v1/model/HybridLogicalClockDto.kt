package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a Hybrid Logical Clock.
 *
 * @property physicalTime The physical time component of the clock.
 * @property logicalCounter The logical counter-component of the clock.
 */
@Serializable
data class HybridLogicalClockDto(
    val physicalTime: Long,
    val logicalCounter: Int,
) {
    companion object {

        /**
         * Creates a new [HybridLogicalClockDto] with the current system time and a logical counter of 0.
         *
         * @return A new instance of [HybridLogicalClockDto] with the current physical time.
         */
        fun now(): HybridLogicalClockDto = HybridLogicalClockDto(System.currentTimeMillis(), 0)
    }
}
