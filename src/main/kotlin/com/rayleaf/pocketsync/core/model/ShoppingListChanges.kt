package com.rayleaf.pocketsync.core.model

/**
 * A part of a shopping list's state, as exchanged in one direction of a sync.
 *
 * @property name The name of the list, or `null` if it is not part of these changes.
 * @property categoryOrder The category order of the list, or `null` if it is not part of these changes.
 * @property items The items that are part of these changes, each with all of its fields.
 */
data class ShoppingListChanges(
    val name: CrdtField<String>? = null,
    val categoryOrder: CrdtField<List<String>>? = null,
    val items: Collection<ShoppingItem> = emptyList(),
)
