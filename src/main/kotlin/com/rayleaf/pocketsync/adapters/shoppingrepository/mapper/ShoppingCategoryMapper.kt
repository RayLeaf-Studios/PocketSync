package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingCategoryEntity
import com.rayleaf.pocketsync.core.model.ShoppingCategory

object ShoppingCategoryMapper {
    fun ShoppingCategory.toEntity() = ShoppingCategoryEntity(
        name = name,
        items = items.map { it.toEntity() }
    )

    fun ShoppingCategoryEntity.toCore() = ShoppingCategory(
        name = name,
        items = items.map { it.toCore() }
    )
}
