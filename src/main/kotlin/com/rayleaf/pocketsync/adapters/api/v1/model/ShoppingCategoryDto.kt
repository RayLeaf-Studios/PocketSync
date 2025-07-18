package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a shopping category.
 *
 * @property name The name of the shopping category.
 * @property items The list of shopping items in this category.
 */
@Serializable
data class ShoppingCategoryDto(
    val name: String,
    val items: List<ShoppingItemDto>,
)
