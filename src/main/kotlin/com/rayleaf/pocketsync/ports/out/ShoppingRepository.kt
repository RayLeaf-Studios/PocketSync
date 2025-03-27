package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Interface representing the ShoppingRepository.
 * This repository provides methods to manage shopping items.
 */
interface ShoppingRepository {

    /**
     * Creates a new shopping item.
     *
     * @param newShoppingItem The new shopping item to be created.
     * @return The created shopping item.
     */
    fun createItem(newShoppingItem: NewShoppingItem): ShoppingItem

    /**
     * Retrieves all shopping items.
     *
     * @return A list of all shopping items.
     */
    fun getItems(): List<ShoppingItem>

    fun getItemById(id: String): ShoppingItem?
}