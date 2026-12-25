package com.rayleaf.pocketsync.core.model

/**
 * The synced state of a shopping list. Categories are not stored: they follow from the `category` field of
 * the items.
 *
 * @property id The UUID of the list, created by the device that shared it. Knowing it grants access to
 * the list.
 * @property name The name of the list.
 * @property categoryOrder The order in which category codes are shown, or `null` if no device has set one.
 * @property items The items of the list by item id, deleted ones included.
 */
data class ShoppingList(
    val id: String,
    val name: CrdtField<String>,
    val categoryOrder: CrdtField<List<String>>?,
    val items: Map<String, ShoppingItem>,
) {

    /**
     * Merges two replicas of the same list. The result is the same in either direction, for any grouping
     * of several merges, and merging a list with itself changes nothing.
     *
     * @param other Another replica of this list.
     * @return The merged list.
     * @throws IllegalArgumentException if [other] is a different list.
     */
    fun merge(other: ShoppingList): ShoppingList {
        require(id == other.id) { "Cannot merge list '$id' with list '${other.id}'" }

        return merge(ShoppingListChanges(other.name, other.categoryOrder, other.items.values))
    }

    /**
     * Merges a set of changes into this list.
     *
     * @param changes The changes to merge in.
     * @return The merged list, or this list if the changes held nothing new.
     */
    fun merge(changes: ShoppingListChanges): ShoppingList {
        val mergedItems = items.toMutableMap()
        changes.items.forEach { item -> mergedItems.merge(item.id, item, ShoppingItem::merge) }

        val merged = ShoppingList(
            id = id,
            name = changes.name?.let(name::merge) ?: name,
            categoryOrder = when {
                changes.categoryOrder == null -> categoryOrder
                categoryOrder == null -> changes.categoryOrder
                else -> categoryOrder.merge(changes.categoryOrder)
            },
            items = mergedItems,
        )

        return if (merged == this) this else merged
    }
}
