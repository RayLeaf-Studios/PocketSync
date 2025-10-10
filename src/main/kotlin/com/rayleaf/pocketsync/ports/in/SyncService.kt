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
     * Adds a new shopping item to a list.
     * If a list with the same name already exists, an error is thrown.
     *
     * @param list The list to be added.
     * @return The added shopping item.
     */
    fun addShoppingList(list: NewShoppingList): ShoppingList

    /**
     * Adds a new shopping item to a list.
     *
     * @param listId The ID of the shopping list to add the item to.
     * @param item The shopping item (of type ShoppingItem) to be added.
     * @return The added shopping item.
     */
    fun addShoppingItem(listId: String, item: NewShoppingItem, category: String): ShoppingItem

    /**
     * Retrieves a shopping list by its name.
     *
     * @param name The name of the shopping list to retrieve.
     * @return The shopping list associated with the given name.
     */
    fun getShoppingLists(name: String): Collection<ShoppingList>

    /**
     * Retrieves a shopping list by its ID.
     *
     * @param id The ID of the shopping list to retrieve.
     * @return The shopping list associated with the given ID.
     */
    fun getShoppingList(id: String): ShoppingList

    /**
     * Checks if a shopping list exists by its ID or name.
     *
     * @param idOrName The ID or name of the shopping list to check.
     * @return True if the shopping list exists, false otherwise.
     */
    fun doesShoppingListExist(idOrName: String): Boolean

    /**
     * Deletes a shopping list by its ID.
     *
     * @param id The ID of the shopping list to delete.
     */
    fun deleteShoppingList(id: String)

    /**
     * Deletes a shopping item from a list.
     * Disregards the hlc completely and identifies an item by its full content.
     *
     * @param listId The ID of the shopping list.
     * @param itemId The ID of the shopping item to be deleted.
     */
    fun deleteShoppingItem(listId: String, category: String, itemId: String)

    /**
     * Updates a shopping item in a list.
     * Disregards the hlc completely and identifies an item by its full content.
     *
     * @param listId The ID of the shopping list.
     * @param category The category of the shopping item.
     * @param oldItemId The ID of the old shopping item to be replaced.
     * @param newItem The new shopping item to replace the old one.
     * @return The updated shopping item.
     */
    fun updateShoppingItem(listId: String, category: String, oldItemId: String, newItem: ShoppingItem): ShoppingItem
}
