package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for what a device sends to sync a shopping list.
 *
 * @property since The cursor of the device's last sync. Left out to get the whole list.
 * @property name The name of the shopping list, if the device changed it.
 * @property categoryOrder The order of the category codes, if the device changed it.
 * @property items The items the device added or changed, each with all of its fields.
 */
@Serializable
data class SyncRequestDto(
    val since: Long? = null,
    val name: CrdtFieldDto<String>? = null,
    val categoryOrder: CrdtFieldDto<List<String>>? = null,
    val items: List<ShoppingItemDto> = emptyList(),
)
