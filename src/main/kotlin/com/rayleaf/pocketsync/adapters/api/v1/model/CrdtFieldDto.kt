package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

@Serializable
data class CrdtFieldDto<T>(
    val value: T,
    val hlc: HybridLogicalClockDto = HybridLogicalClockDto.now()
)
