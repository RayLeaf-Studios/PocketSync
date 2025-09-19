package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a new shopping category.
 *
 * @property name The name of the shopping category.
 * @property items The list of shopping items in this category.
 */
@Serializable
data class NewShoppingCategoryDto(
    val name: String,
    val items: List<NewShoppingItemDto>,
)
