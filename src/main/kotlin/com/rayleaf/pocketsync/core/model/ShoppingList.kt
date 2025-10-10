package com.rayleaf.pocketsync.core.model

/**
 * Represents a shopping list, containing a name and a collection of shopping categories.
 *
 * @property id The unique identifier of the shopping list.
 * @property name The name of the shopping list.
 * @property content The collection of shopping categories in this list.
 */
data class ShoppingList(
    val id: String,
    var name: String,
    var content: List<ShoppingCategory>
) : Mergeable
