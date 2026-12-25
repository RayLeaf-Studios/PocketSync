package com.rayleaf.pocketsync.adapters.sharecoderepository.model

import org.bson.codecs.pojo.annotations.BsonId
import java.time.Instant

/**
 * Entity representing the share code of a shopping list.
 *
 * @property listId The UUID of the shopping list. Being the document's id, it allows only one code per list.
 * @property code The digits of the code.
 * @property expiresAt When the code expires. Stored as a date, because MongoDB deletes the document by it.
 */
data class ShareCodeEntity(
    @param:BsonId
    val listId: String,
    val code: String,
    val expiresAt: Instant,
)
