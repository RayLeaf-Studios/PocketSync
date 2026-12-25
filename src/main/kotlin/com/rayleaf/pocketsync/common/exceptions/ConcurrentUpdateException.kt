package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a list kept changing while the server tried to write to it and the server gave up. Nothing
 * the device sent was applied; the same request can be sent again.
 *
 * @param listId The id of the list that could not be written.
 */
class ConcurrentUpdateException(listId: String) :
    CommonException("Shopping list '$listId' is being changed by too many requests at once")
