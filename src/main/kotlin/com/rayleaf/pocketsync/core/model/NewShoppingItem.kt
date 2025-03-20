package com.rayleaf.pocketsync.core.model

data class NewShoppingItem(
    val name: String,
    val tag: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
)
