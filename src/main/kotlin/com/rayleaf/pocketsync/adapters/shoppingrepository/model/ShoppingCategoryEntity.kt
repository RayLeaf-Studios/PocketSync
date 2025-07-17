package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.Serializable

@Serializable
data class ShoppingCategoryEntity(
    val name: String,
    val items: List<ShoppingItemEntity>
)
