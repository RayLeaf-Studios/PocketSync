package com.rayleaf.pocketsync.core.model

import kotlinx.serialization.Serializable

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
