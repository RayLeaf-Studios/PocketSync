package com.rayleaf.pocketsync.adapters.api.v1.model

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import kotlinx.serialization.Serializable

@Serializable
data class NewShoppingItemDto(
    val name: String,
    val tag: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean = false,
    val listId: String,
)

internal fun NewShoppingItemDto.toCore(): NewShoppingItem =
    NewShoppingItem(
        name = name,
        tag = tag,
        suggestedUnit = suggestedUnit,
        amount = amount,
        unit = unit,
        checked = checked,
        listId = listId,
    )
