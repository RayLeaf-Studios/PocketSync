package com.rayleaf.pocketsync.core.model

/**
 * Represents a new shopping list to be created, containing a name and a collection of shopping categories.
 *
 * @property name The name of the shopping list.
 * @property content The collection of shopping categories in this list.
 */
data class NewShoppingList(
    var name: String,
    var content: List<NewShoppingCategory>,
)
