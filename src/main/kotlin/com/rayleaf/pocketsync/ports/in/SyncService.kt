package com.rayleaf.pocketsync.ports.`in`

import com.rayleaf.pocketsync.core.model.CreateResult
import com.rayleaf.pocketsync.core.model.ListEvent
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingListChanges
import com.rayleaf.pocketsync.core.model.SyncResult
import kotlinx.coroutines.flow.Flow

/**
 * Interface representing the SyncService.
 * This service keeps the server's copy of every shared shopping list and merges the changes devices send.
 */
interface SyncService {

    /**
     * Shares a shopping list by creating it on the server. If the list already exists, the given state is
     * merged into it instead, so the request can be repeated safely.
     *
     * @param list The state of the list on the device that shares it.
     * @return Whether the list was created, and its state on the server.
     */
    fun createShoppingList(list: ShoppingList): CreateResult

    /**
     * Merges the changes a device made into a shopping list and returns what changed on the server since
     * the device last synced. Sending the same request twice changes nothing.
     *
     * @param listId The id of the shopping list.
     * @param since The cursor the device got from its last sync, or `null` to get the whole list.
     * @param changes What the device changed since its last sync.
     * @return The changes the device has not seen, and its new cursor.
     */
    fun syncShoppingList(listId: String, since: Long?, changes: ShoppingListChanges): SyncResult

    /**
     * Deletes a shopping list for every device.
     *
     * @param listId The id of the shopping list to delete.
     */
    fun deleteShoppingList(listId: String)

    /**
     * Watches a shopping list. The first event tells the current version of the list, so a change made
     * before the device started watching is not missed. The flow ends after the list was deleted.
     *
     * @param listId The id of the shopping list. If there is none with this id, this call fails and not
     * only the returned flow.
     * @return The events of the list, for as long as they are collected.
     */
    fun watchShoppingList(listId: String): Flow<ListEvent>
}
