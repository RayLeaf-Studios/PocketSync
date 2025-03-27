package com.rayleaf.pocketsync.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItem(
    val id: String,
    var name: CrdtField<String>,
    var tag: CrdtField<String>,
    var suggestedUnit: CrdtField<String?>,
    var amount: CrdtField<Float?>,
    var unit: CrdtField<String?>,
    var checked: CrdtField<Boolean>,
    val listId: String,
)

@Serializable
data class NewShoppingItem(
    val name: String,
    val tag: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean = false,
    val listId: String,
)
