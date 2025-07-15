package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.model.HybridLogicalClockDto
import com.rayleaf.pocketsync.core.model.HybridLogicalClock

/**
 * Mapper functions to convert between [HybridLogicalClockDto] and [HybridLogicalClock].
 */
object HybridLogicalClockMapper {

    /**
     * Mapper functions to convert [HybridLogicalClockDto] to [HybridLogicalClock].
     */
    fun HybridLogicalClockDto.toCore() = HybridLogicalClock(physicalTime, logicalCounter)

    /**
     * Mapper functions to convert [HybridLogicalClock] to [HybridLogicalClockDto].
     */
    fun HybridLogicalClock.toDto() = HybridLogicalClockDto(physicalTime, logicalCounter)
}
