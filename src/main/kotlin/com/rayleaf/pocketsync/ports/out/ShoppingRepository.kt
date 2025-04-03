package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList

/**
 * Interface representing the ShoppingRepository.
 * This repository provides methods to manage shopping items.
 */
interface ShoppingRepository {

    /**
     * Adds a new shopping item to a list.
     *
     * @param listId The ID of the shopping list to add the item to.
     * @param newShoppingItem The new shopping item to be added.
     * @return The added shopping item.
     */
    fun createItem(listId: String, newShoppingItem: NewShoppingItem): ShoppingItem

    /**
     * Retrieves all shopping items for a given list ID.
     *
     * @param listId The ID of the shopping list to retrieve items from.
     * @return A list of shopping items for the specified list ID.
     */
    fun getItems(listId: String): List<ShoppingItem>

    fun getItem(listId: String, itemId: String): ShoppingItem

    fun saveItem(shoppingItem: ShoppingItem): ShoppingItem

    /**
     * Creates a new shopping list.
     *
     * @param listName The name of the new shopping list.
     * @return The created shopping list.
     */
    fun createList(listName: String): ShoppingList
}