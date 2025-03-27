package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingListEntity(
    @SerialName("_id") val id: String,
    val name: String,
)
