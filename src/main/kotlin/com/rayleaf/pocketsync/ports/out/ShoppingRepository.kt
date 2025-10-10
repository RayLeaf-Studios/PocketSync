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
     * Adds a new shopping item to a list.
     *
     * @param listId The ID of the shopping list to add the item to.
     * @param shoppingItem The shopping item to be added.
     * @param category The category of the shopping item.
     * @return The added shopping item.
     */
    fun createItem(listId: String, shoppingItem: NewShoppingItem, category: String): ShoppingItem

    /**
     * Creates a new shopping list.
     *
     * @param list The shopping list to be created.
     * @return The created shopping list.
     */
    fun createList(list: NewShoppingList): ShoppingList

    /**
     * Retrieves all shopping lists.
     *
     * @return A collection of all shopping lists.
     */
    fun getAllLists(): Collection<ShoppingList>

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
     * Deletes a shopping item from a list.
     * Disregards the hlc completely and identifies an item by its full content.
     *
     * @param listId The ID of the shopping list.
     * @param itemId The ID of the shopping item to be deleted.
     */
    fun deleteShoppingItem(listId: String, category: String, itemId: String)

    /**
     * Deletes a category from a shopping list.
     *
     * @param listId The ID of the shopping list.
     * @param name The name of the category to be deleted.
     */
    fun deleteCategory(listId: String, name: String)

    /**
     * Updates a shopping item in a list.
     *
     * @param listId The ID of the shopping list.
     * @param category The category of the shopping item.
     * @param oldItemId The id of the old shopping item to be updated.
     * @param newItem The new shopping item with updated details.
     * @return The updated shopping item.
     */
    fun updateShoppingItem(
        listId: String,
        category: String,
        oldItemId: String,
        newItem: ShoppingItem,
    ): ShoppingItem
}
