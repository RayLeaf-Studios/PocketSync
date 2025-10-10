package com.rayleaf.pocketsync.core.model

/**
 * Represents a new shopping category to be added to a shopping list.
 *
 * @property name The name of the shopping category.
 * @property items The list of items in this category.
 */
data class NewShoppingCategory(
    var name: String,
    var items: List<NewShoppingItem>,
)
