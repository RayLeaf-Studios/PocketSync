package com.rayleaf.pocketsync.ports.`in`

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.NewShoppingList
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
    fun addShoppingItem(item: NewShoppingItem): ShoppingItem

    /**
     * Retrieves all shopping items.
     *
     * @return A list of all shopping items.
     */
    fun getShoppingItems(): List<ShoppingItem>

    /**
     * Retrieves a shopping item by its ID.
     *
     * @param id The ID of the shopping item to retrieve.
     * @return The shopping item with the specified ID.
     */
    fun getShoppingItemById(id: String): ShoppingItem

    /**
     * Creates a new shopping list.
     *
     * @param newList The name of the new shopping list.
     * @return The created shopping list.
     */
    fun createShoppingList(newList: NewShoppingList): ShoppingList
}