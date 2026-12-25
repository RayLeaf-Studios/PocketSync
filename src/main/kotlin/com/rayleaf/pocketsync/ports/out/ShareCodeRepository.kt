package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.ShareCode

/**
 * Interface representing the ShareCodeRepository.
 * This repository stores at most one share code per shopping list, and no code twice. A code that has
 * expired counts as not stored.
 */
interface ShareCodeRepository {

    /**
     * Makes the share code of a shopping list last longer.
     *
     * @param listId The id of the shopping list.
     * @param expiresAt When the code expires from now on, in milliseconds since the epoch.
     * @param now The current time in milliseconds since the epoch.
     * @return The code, or `null` if the list has none.
     */
    fun extend(listId: String, expiresAt: Long, now: Long): ShareCode?

    /**
     * Stores a new share code.
     *
     * @param shareCode The code to store.
     * @param now The current time in milliseconds since the epoch.
     * @return `true` if it was stored, `false` if the code is taken or the list already has one.
     */
    fun insert(shareCode: ShareCode, now: Long): Boolean

    /**
     * Retrieves a share code.
     *
     * @param code The digits of the code.
     * @param now The current time in milliseconds since the epoch.
     * @return The code and what it stands for, or `null` if it is not stored.
     */
    fun find(code: String, now: Long): ShareCode?
}
