package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a Hybrid Logical Clock.
 *
 * @property physicalTime The physical time component of the clock.
 * @property logicalCounter The logical counter-component of the clock, defaulting to 0.
 */
@Serializable
data class HybridLogicalClockDto(
    val physicalTime: Long,
    val logicalCounter: Int = 0,
) {
    companion object {

        /**
         * Creates a new HybridLogicalClockDto instance with the current system time.
         *
         * @return A HybridLogicalClockDto instance with the current physical time.
         */
        fun now(): HybridLogicalClockDto = HybridLogicalClockDto(System.currentTimeMillis())
    }
}
