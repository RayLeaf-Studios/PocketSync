package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import kotlinx.serialization.Serializable

@Serializable
data class NewShoppingItemEntity(
    val name: CrdtField<String>,
    val tag: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<Float?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean> = CrdtField(false),
    val listId: String,
)

fun NewShoppingItem.toEntity(): NewShoppingItemEntity {
    return NewShoppingItemEntity(
        name = CrdtField(name),
        tag = CrdtField(tag),
        suggestedUnit = CrdtField(suggestedUnit),
        amount = CrdtField(amount),
        unit = CrdtField(unit),
        checked = CrdtField(checked),
        listId = listId,
    )
}