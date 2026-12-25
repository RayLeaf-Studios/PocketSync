package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a failed request.
 *
 * @property error A fixed code a device can act on, for example `RESYNC_REQUIRED`.
 * @property message A description of the failure for a developer.
 * @property serverTime The server's time in milliseconds since the epoch.
 */
@Serializable
data class ErrorDto(
    val error: String,
    val message: String,
    val serverTime: Long,
)
