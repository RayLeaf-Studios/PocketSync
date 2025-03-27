package com.rayleaf.pocketsync.ports.`in`

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem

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

    fun getShoppingItemById(id: String): ShoppingItem
}