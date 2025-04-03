package com.rayleaf.pocketsync.adapters.api.v1.model

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItemDto(
    val id: String,
    var name: CrdtField<String>,
    var tag: CrdtField<String>,
    var suggestedUnit: CrdtField<String?>,
    var amount: CrdtField<Float?>,
    var unit: CrdtField<String?>,
    var checked: CrdtField<Boolean>,
    val listId: String,
)

internal fun ShoppingItemDto.toCore(): ShoppingItem =
    ShoppingItem(id, name, tag, suggestedUnit, amount, unit, checked, listId)

@Serializable
data class NewShoppingItemDto(
    val name: String,
    val tag: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean = false,
)

internal fun NewShoppingItemDto.toCore(listId: String): NewShoppingItem =
    NewShoppingItem(name, tag, suggestedUnit, amount, unit, checked, listId)
