package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a Hybrid Logical Clock.
 *
 * @property physicalTime The physical time component of the clock, in milliseconds since the epoch.
 * @property logicalCounter The logical counter-component of the clock.
 * @property nodeId The id of the installation that created the timestamp.
 */
@Serializable
data class HybridLogicalClockDto(
    val physicalTime: Long,
    val logicalCounter: Int,
    val nodeId: String,
)
