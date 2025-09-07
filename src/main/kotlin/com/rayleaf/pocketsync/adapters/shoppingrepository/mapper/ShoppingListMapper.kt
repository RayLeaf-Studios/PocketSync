package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.ShoppingList
import org.bson.types.ObjectId

object ShoppingListMapper {
    fun ShoppingList.toEntity() = ShoppingListEntity(
        id = ObjectId(id),
        name = name,
        content = content.map { it.toEntity() }
    )

    fun ShoppingListEntity.toCore() = ShoppingList(
        id = id.toHexString(),
        name = name,
        content = content.map { it.toCore() }
    )
}
