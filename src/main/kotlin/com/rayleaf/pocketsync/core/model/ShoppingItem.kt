package com.rayleaf.pocketsync.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItem(
    val id: CrdtField<Long>,
    var name: CrdtField<String>,
    var tag: CrdtField<String>,
    var suggestedUnit: CrdtField<String?>,
    var amount: CrdtField<Float?>,
    var unit: CrdtField<String?>,
    var checked: CrdtField<Boolean>,
)