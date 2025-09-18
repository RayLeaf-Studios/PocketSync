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
    fun createItem(listId: String, newShoppingItem: NewShoppingItem, category: String): ShoppingItem

    /**
     * Creates a new shopping list.
     *
     * @param list The shopping list to be created.
     * @return The created shopping list.
     */
    fun createList(list: ShoppingList): ShoppingList

    /**
     * Retrieves shopping lists by their name.
     * The first 10 lists that contain the given name will be returned.
     *
     * @param name The name of the shopping lists to retrieve.
     * @return A collection of shopping lists that match the given name.
     */
    fun getListsByName(name: String): Collection<ShoppingList>

    /**
     * Checks if a shopping list name is already taken.
     *
     * @param name The name to check for availability.
     * @return True if the name is taken, false otherwise.
     */
    fun isListNameTaken(name: String): Boolean

    /**
     * Checks if a shopping list exists by its ID.
     *
     * @param id The ID of the shopping list to check.
     * @return True if the shopping list exists, false otherwise.
     */
    fun doesListExistById(id: String): Boolean

    /**
     * Deletes a shopping list by its ID.
     *
     * @param id The ID of the shopping list to delete.
     */
    fun deleteList(id: String)

    /**
     * Legacy method for deleting a shopping item from a list.
     * Disregards the hlc completely and identifies an item by its full content.
     * Will be deprecated once live editing will be implemented.
     *
     * @param listId The ID of the shopping list.
     * @param item The shopping item to be deleted.
     */
    fun deleteShoppingItemLegacy(listId: String, category: String, item: ShoppingItem)
}
