package com.rayleaf.pocketsync.core.model


data class ShoppingItem(
    var name: CrdtField<String>,
    var suggestedUnit: CrdtField<String?>,
    var amount: CrdtField<Float?>,
    var unit: CrdtField<String?>,
    var checked: CrdtField<Boolean>,
) : Mergeable

data class NewShoppingItem(
    val name: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean = false,
)
