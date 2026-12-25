package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for what the server answers to a sync.
 *
 * @property cursor The value the device sends as `since` in its next sync.
 * @property serverTime The server's time in milliseconds since the epoch.
 * @property name The current name of the shopping list.
 * @property categoryOrder The current order of the category codes, if one was ever set.
 * @property items The items that changed since the device's cursor, deleted ones included.
 */
@Serializable
data class SyncResponseDto(
    val cursor: Long,
    val serverTime: Long,
    val name: CrdtFieldDto<String>,
    val categoryOrder: CrdtFieldDto<List<String>>? = null,
    val items: List<ShoppingItemDto>,
)
