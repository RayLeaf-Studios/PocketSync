package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingItemEntity(
    val name: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<Float?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean>,
)
