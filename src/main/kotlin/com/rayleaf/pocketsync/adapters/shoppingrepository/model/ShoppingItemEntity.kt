package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.ShoppingItem
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItemEntity(
    val name: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<Float?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean>,
)

fun ShoppingItemEntity.toCore(): ShoppingItem {
    return ShoppingItem(
        name = name,
        suggestedUnit = suggestedUnit,
        amount = amount,
        unit = unit,
        checked = checked,
    )
}
