package com.rayleaf.pocketsync.core.model

/**
 * A shopping list as the server keeps it: the synced state plus the bookkeeping needed to answer "what
 * changed since my last sync?".
 *
 * @property list The synced state of the list.
 * @property version Counts the changes to this list on the server. It is the cursor handed to devices and
 * the value the storage checks before it writes.
 * @property purgedThrough The highest [ItemSyncState.version] of any tombstone that was dropped. A device
 * whose cursor is lower has missed a deletion that the server can no longer tell it about.
 * @property itemStates The bookkeeping for every item in [list], by item id.
 */
data class StoredShoppingList(
    val list: ShoppingList,
    val version: Long,
    val purgedThrough: Long,
    val itemStates: Map<String, ItemSyncState>,
) {

    /**
     * Merges [changes] into the list and drops tombstones the server has kept for long enough.
     *
     * @param changes The changes a device sent.
     * @param now The server's current time in milliseconds since the epoch.
     * @param tombstoneRetentionMillis How long a deleted item is kept after it last changed on the server.
     * @return The new state with [version] increased by one, or this state if nothing changed.
     */
    fun sync(changes: ShoppingListChanges, now: Long, tombstoneRetentionMillis: Long): StoredShoppingList {
        val nextVersion = version + 1
        val merged = list.merge(changes)

        val states = itemStates.toMutableMap()
        changes.items.forEach { item ->
            if (merged.items[item.id] != list.items[item.id]) states[item.id] = ItemSyncState(nextVersion, now)
        }

        val expired = merged.items.values
            .filter { it.deleted.value && states.getValue(it.id).changedAt < now - tombstoneRetentionMillis }
            .map { it.id }
            .toSet()

        if (merged === list && expired.isEmpty()) return this

        return StoredShoppingList(
            list = merged.copy(items = merged.items - expired),
            version = nextVersion,
            purgedThrough = maxOf(purgedThrough, expired.maxOfOrNull { states.getValue(it).version } ?: 0L),
            itemStates = states - expired,
        )
    }

    /**
     * Returns the items that changed on the server after the given cursor.
     *
     * @param since A cursor from an earlier sync, or `null` to get every item.
     * @return The changed items, deleted ones included.
     */
    fun itemsChangedAfter(since: Long?): List<ShoppingItem> =
        if (since == null) list.items.values.toList()
        else list.items.values.filter { itemStates.getValue(it.id).version > since }

    companion object {

        /**
         * Creates the stored state of a list that is new to the server.
         *
         * @param list The initial state of the list.
         * @param now The server's current time in milliseconds since the epoch.
         * @return The stored list at version 1.
         */
        fun create(list: ShoppingList, now: Long): StoredShoppingList = StoredShoppingList(
            list = list,
            version = 1,
            purgedThrough = 0,
            itemStates = list.items.mapValues { ItemSyncState(version = 1, changedAt = now) },
        )
    }
}

/**
 * The server's bookkeeping for one item.
 *
 * @property version The [StoredShoppingList.version] at which the item last changed on the server.
 * @property changedAt The server time of that change, in milliseconds since the epoch. Only used to decide
 * when a tombstone may be dropped; it plays no part in merging.
 */
data class ItemSyncState(val version: Long, val changedAt: Long)
