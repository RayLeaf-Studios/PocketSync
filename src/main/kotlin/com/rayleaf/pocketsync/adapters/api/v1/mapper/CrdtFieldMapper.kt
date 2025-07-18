package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.HybridLogicalClockMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.HybridLogicalClockMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.CrdtFieldDto
import com.rayleaf.pocketsync.core.model.CrdtField

/**
 * Mapper functions for converting between [CrdtField] and [CrdtFieldDto].
 *
 * This object provides extension functions to convert between the core model
 * and its Data Transfer Object (DTO) representation.
 */
object CrdtFieldMapper {
    /**
     * Mapper functions to convert [CrdtField] to [CrdtFieldDto].
     */
    fun <T> CrdtField<T>.toDto() = CrdtFieldDto(value, hlc.toDto())

    /**
     * Mapper functions to convert [CrdtFieldDto] to [CrdtField].
     */
    fun <T> CrdtFieldDto<T>.toCore() = CrdtField(value, hlc.toCore())
}
