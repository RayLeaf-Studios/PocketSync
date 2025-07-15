package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

@Serializable
data class HybridLogicalClockDto(
    val physicalTime: Long,
    val logicalCounter: Int = 0
) {
    companion object {
        fun now(): HybridLogicalClockDto = HybridLogicalClockDto(System.currentTimeMillis())
    }
}
