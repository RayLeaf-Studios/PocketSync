package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.StoredShoppingList

/**
 * Interface representing the ShoppingRepository.
 * This repository stores each shopping list as one unit and only overwrites a list if nobody else changed
 * it in the meantime.
 */
interface ShoppingRepository {

    /**
     * Retrieves a shopping list by its id.
     *
     * @param id The id of the shopping list.
     * @return The stored shopping list, or `null` if there is none with this id.
     */
    fun findList(id: String): StoredShoppingList?

    /**
     * Stores a shopping list that is new to the server.
     *
     * @param list The shopping list to store.
     * @return `true` if it was stored, `false` if a list with this id already exists.
     */
    fun insertList(list: StoredShoppingList): Boolean

    /**
     * Overwrites a shopping list, provided it is still at the version it was read at.
     *
     * @param list The new state of the shopping list.
     * @param expectedVersion The version of the list when it was read.
     * @return `true` if it was written, `false` if the list was changed or deleted in the meantime.
     */
    fun replaceList(list: StoredShoppingList, expectedVersion: Long): Boolean

    /**
     * Deletes a shopping list by its id.
     *
     * @param id The id of the shopping list to delete.
     * @return `true` if it was deleted, `false` if there is none with this id.
     */
    fun deleteList(id: String): Boolean
}
