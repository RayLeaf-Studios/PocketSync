package com.rayleaf.pocketsync.ports.`in`

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList

/**
 * Interface representing the SyncService.
 * This service provides methods to manage shopping items.
 */
interface SyncService {

    /**
     * Adds a new shopping item.
     *
     * @param item The new shopping item to be added.
     * @return The added shopping item.
     */
    fun addShoppingItemToList(listId: String, item: NewShoppingItem): ShoppingItem

    /**
     * Retrieves all shopping items.
     *
     * @return A list of all shopping items.
     */
    fun getShoppingItems(listId: String): List<ShoppingItem>

    /**
     * Creates a new shopping list.
     *
     * @param listName The name of the new shopping list.
     * @return The created shopping list.
     */
    fun createShoppingList(listName: String): ShoppingList

    fun updateItem(item: ShoppingItem): ShoppingItem
}