package com.rayleaf.pocketsync.core.model

data class ShoppingItem(
    val id: Long,
    var name: String,
    var tag: String,
    var suggestedUnit: String?,
    var amount: Float?,
    var unit: String?,
    var checked: Boolean,
)