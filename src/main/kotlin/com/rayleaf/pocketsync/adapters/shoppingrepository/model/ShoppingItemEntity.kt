package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.ShoppingItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItemEntity(
    @SerialName("_id") val id: String,
    val name: CrdtField<String>,
    val tag: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<Float?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean>,
    val listId: String,
)

fun ShoppingItemEntity.toCore(): ShoppingItem {
    return ShoppingItem(
        id = id,
        name = name,
        tag = tag,
        suggestedUnit = suggestedUnit,
        amount = amount,
        unit = unit,
        checked = checked,
        listId = listId,
    )
}