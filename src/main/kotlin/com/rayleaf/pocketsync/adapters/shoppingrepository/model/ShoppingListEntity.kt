package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId

/**
 * Entity representing a shopping list.
 *
 * @property id The unique identifier for the shopping list.
 * @property name The name of the shopping list.
 * @property content The collection of shopping categories in this shopping list.
 */
data class ShoppingListEntity(
    @param:BsonId
    val id: ObjectId?,
    val name: String,
    val content: Collection<ShoppingCategoryEntity>,
)
