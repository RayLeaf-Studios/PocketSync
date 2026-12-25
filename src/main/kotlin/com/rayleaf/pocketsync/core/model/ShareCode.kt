package com.rayleaf.pocketsync.core.model

/**
 * A short code that stands for a shopping list for a limited time, so that people can tell it to each other.
 *
 * @property code The digits of the code, without any grouping.
 * @property listId The id of the shopping list it stands for.
 * @property expiresAt When it stops working, in milliseconds since the epoch.
 */
data class ShareCode(val code: String, val listId: String, val expiresAt: Long)
