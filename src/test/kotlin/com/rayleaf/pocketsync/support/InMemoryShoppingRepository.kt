package com.rayleaf.pocketsync.support

import com.rayleaf.pocketsync.core.model.StoredShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import java.util.concurrent.ConcurrentHashMap

/**
 * A [ShoppingRepository] that keeps the lists in memory and follows the same rule as the real one: a list
 * is only overwritten if it is still at the expected version.
 */
class InMemoryShoppingRepository : ShoppingRepository {
    private val lists = ConcurrentHashMap<String, StoredShoppingList>()

    /** Runs right before every [replaceList]. A test uses it to slip in a change by "someone else". */
    var beforeReplace: () -> Unit = {}

    /** How often [replaceList] and [insertList] were called. */
    var writeAttempts = 0
        private set

    override fun findList(id: String): StoredShoppingList? = lists[id]

    override fun insertList(list: StoredShoppingList): Boolean {
        writeAttempts++
        return lists.putIfAbsent(list.list.id, list) == null
    }

    override fun replaceList(list: StoredShoppingList, expectedVersion: Long): Boolean {
        writeAttempts++
        beforeReplace()

        var replaced = false
        lists.computeIfPresent(list.list.id) { _, current ->
            replaced = current.version == expectedVersion
            if (replaced) list else current
        }
        return replaced
    }

    override fun deleteList(id: String): Boolean = lists.remove(id) != null
}
