package com.rayleaf.pocketsync.ports.`in`

import com.rayleaf.pocketsync.core.model.ShareCode

/**
 * Interface representing the ShareCodeService.
 * This service hands out short codes people can tell each other instead of the id of a shopping list.
 */
interface ShareCodeService {

    /**
     * Returns the share code of a shopping list. A list has one code at a time: as long as it is valid,
     * asking again returns the same code and makes it last for the full time again.
     *
     * @param listId The id of the shopping list.
     * @return The code.
     */
    fun getShareCode(listId: String): ShareCode

    /**
     * Finds the shopping list a share code stands for.
     *
     * @param code The digits of the code, without any grouping.
     * @return The id of the shopping list.
     */
    fun findListId(code: String): String
}
