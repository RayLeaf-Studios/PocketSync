package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

@Serializable
class ShoppingListDto(
    val name: String,
    val list: List<ShoppingCategoryDto>
)
