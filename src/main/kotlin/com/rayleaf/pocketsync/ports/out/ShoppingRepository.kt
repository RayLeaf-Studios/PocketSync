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
     * Creates a new shopping list.
     *
     * @param list The shopping list to be created.
     * @return The created shopping list.
     */
    fun createList(list: ShoppingList): ShoppingList

    /**
     * Retrieves a shopping list by its name.
     *
     * @param name The name of the shopping list to retrieve.
     * @return The shopping list with the specified name.
     */
    fun getListsByName(name: String): Collection<ShoppingList>
}
