package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItemDto(
    var name: CrdtFieldDto<String>,
    var suggestedUnit: CrdtFieldDto<String?>,
    var amount: CrdtFieldDto<Float?>,
    var unit: CrdtFieldDto<String?>,
    var checked: CrdtFieldDto<Boolean>,
)
