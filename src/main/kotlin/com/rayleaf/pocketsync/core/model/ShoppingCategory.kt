package com.rayleaf.pocketsync.core.model

/**
 * Represents a category in a shopping list, containing a name and a list of items.
 *
 * @property name The name of the shopping category.
 * @property items The list of items in this category.
 */
data class ShoppingCategory(
    var name: String,
    var items: List<ShoppingItem>,
) : Mergeable
