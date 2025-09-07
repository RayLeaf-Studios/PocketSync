package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a shopping list.
 *
 * @property name The name of the shopping list.
 * @property list The list of shopping categories in this shopping list.
 */
@Serializable
data class ShoppingListDto(
    val id: String,
    val name: String,
    val list: List<ShoppingCategoryDto>
)
