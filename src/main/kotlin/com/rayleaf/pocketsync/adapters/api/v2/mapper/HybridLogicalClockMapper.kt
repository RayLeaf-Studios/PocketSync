package com.rayleaf.pocketsync.adapters.api.v2.mapper

import com.rayleaf.pocketsync.adapters.api.v2.model.HybridLogicalClockDto
import com.rayleaf.pocketsync.core.model.HybridLogicalClock

/**
 * Mapper functions to convert between [HybridLogicalClockDto] and [HybridLogicalClock].
 */
object HybridLogicalClockMapper {

    /**
     * Mapper functions to convert [HybridLogicalClockDto] to [HybridLogicalClock].
     */
    fun HybridLogicalClockDto.toCore() = HybridLogicalClock(physicalTime, logicalCounter, nodeId)

    /**
     * Mapper functions to convert [HybridLogicalClock] to [HybridLogicalClockDto].
     */
    fun HybridLogicalClock.toDto() = HybridLogicalClockDto(physicalTime, logicalCounter, nodeId)
}
