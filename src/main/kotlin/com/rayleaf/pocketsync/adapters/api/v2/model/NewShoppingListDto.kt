package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for sharing a shopping list. The id of the list is part of the path.
 *
 * @property name The name of the shopping list.
 * @property categoryOrder The order of the category codes, if the device has one.
 * @property items The items of the shopping list.
 */
@Serializable
data class NewShoppingListDto(
    val name: CrdtFieldDto<String>,
    val categoryOrder: CrdtFieldDto<List<String>>? = null,
    val items: List<ShoppingItemDto> = emptyList(),
)
