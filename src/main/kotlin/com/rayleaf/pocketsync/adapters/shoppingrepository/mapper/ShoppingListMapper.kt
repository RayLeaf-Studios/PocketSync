package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.ShoppingList

object ShoppingListMapper {
    fun ShoppingList.toEntity() = ShoppingListEntity(
        id = null,
        name = name,
        content = content.map { it.toEntity() }
    )

    fun ShoppingListEntity.toCore() = ShoppingList(
        name = name,
        content = content.map { it.toCore() }
    )
}
