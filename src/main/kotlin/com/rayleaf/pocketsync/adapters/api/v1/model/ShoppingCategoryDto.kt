package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

@Serializable
class ShoppingCategoryDto(
    val name: String,
    val items: List<ShoppingItemDto>
)
