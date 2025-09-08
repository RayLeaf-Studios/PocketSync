package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingCategoryMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.ShoppingList
import org.bson.types.ObjectId

/**
 * Mapper object for converting between ShoppingList and ShoppingListEntity.
 */
object ShoppingListMapper {

    /**
     * Converts a ShoppingList to a ShoppingListEntity.
     *
     * @receiver ShoppingList The shopping list to convert.
     * @return ShoppingListEntity The converted shopping list entity.
     */
    fun ShoppingList.toEntity() = ShoppingListEntity(
        id = if (id.isNotBlank()) ObjectId(id) else null,
        name = name,
        content = content.map { it.toEntity() }
    )

    /**
     * Converts a ShoppingListEntity to a ShoppingList.
     *
     * @receiver ShoppingListEntity The shopping list entity to convert.
     * @return ShoppingList The converted shopping list.
     */
    fun ShoppingListEntity.toCore() = ShoppingList(
        id = id!!.toHexString(),
        name = name,
        content = content.map { it.toCore() }
    )
}
