package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
data class ShoppingListEntity(
    @SerialName("_id")
    @Contextual val id: ObjectId?,
    val name: String,
    val content: Collection<ShoppingCategoryEntity>
)
