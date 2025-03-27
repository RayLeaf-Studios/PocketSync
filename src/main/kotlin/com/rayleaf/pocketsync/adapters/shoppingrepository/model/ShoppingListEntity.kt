package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.NewShoppingList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingListEntity(
    @SerialName("_id") val id: String,
    val name: String,
)

@Serializable
data class NewShoppingListEntity(val name: String)

internal fun NewShoppingList.toEntity(): NewShoppingListEntity = NewShoppingListEntity(name = name)
