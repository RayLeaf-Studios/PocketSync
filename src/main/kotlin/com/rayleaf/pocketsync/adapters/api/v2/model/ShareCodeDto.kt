package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for the share code of a shopping list.
 *
 * @property code The digits of the code. Apps show them in two groups of four.
 * @property expiresAt When the code stops working, in milliseconds since the epoch by the server's clock.
 */
@Serializable
data class ShareCodeDto(val code: String, val expiresAt: Long)
