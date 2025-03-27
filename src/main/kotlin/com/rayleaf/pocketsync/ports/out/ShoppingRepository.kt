package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.NewShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList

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

    /**
     * Retrieves a shopping item by its ID.
     *
     * @param id The ID of the shopping item to retrieve.
     * @return The shopping item with the specified ID, or null if not found.
     */
    fun getItemById(id: String): ShoppingItem?

    /**
     * Creates a new shopping list.
     *
     * @param newList The new shopping list to be created.
     * @return The created shopping list.
     */
    fun createList(newList: NewShoppingList): ShoppingList
}