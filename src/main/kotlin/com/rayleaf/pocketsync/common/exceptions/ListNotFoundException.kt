package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a request names a shopping list the server does not have, either because it was never
 * created or because it was deleted.
 *
 * @param listId The id of the list that was asked for.
 */
class ListNotFoundException(listId: String) : CommonException("Shopping list '$listId' not found")
