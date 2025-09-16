package com.rayleaf.pocketsync.adapters.shoppingrepository.model

/**
 * Entity representing a shopping category.
 *
 * @property name The name of the shopping category.
 * @property items The list of shopping items in this category.
 */
data class ShoppingCategoryEntity(
    val name: String,
    val items: List<ShoppingItemEntity> = emptyList(),
)
