package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a CRDT field.
 *
 * @param T The type of the value stored in the CRDT field.
 * @property value The value of the CRDT field.
 * @property hlc The Hybrid Logical Clock of the write that set the value. It always comes from a device.
 */
@Serializable
data class CrdtFieldDto<T>(
    val value: T,
    val hlc: HybridLogicalClockDto,
)
