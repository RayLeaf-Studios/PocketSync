package com.rayleaf.pocketsync.adapters.api.v1.model

import com.rayleaf.pocketsync.core.model.NewShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingList
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingListDto(
    val id: String,
    val name: String,
)

internal fun ShoppingList.toDto(): ShoppingListDto = ShoppingListDto(id = id, name = name)

@Serializable
data class NewShoppingListDto(
    val name: String,
)

internal fun NewShoppingListDto.toCore(): NewShoppingList = NewShoppingList(name = name)