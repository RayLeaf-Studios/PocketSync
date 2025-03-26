package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.Serializable

@Serializable
data class NewShoppingItemResponse(
    val id: String,
    val ok: Boolean,
)
