package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

/**
 * Entity representing a shopping list.
 *
 * @property id The unique identifier for the shopping list.
 * @property name The name of the shopping list.
 * @property content The collection of shopping categories in this shopping list.
 */
@Serializable
data class ShoppingListEntity(
    @SerialName("_id")
    @Contextual val id: ObjectId?,
    val name: String,
    val content: Collection<ShoppingCategoryEntity>
)
