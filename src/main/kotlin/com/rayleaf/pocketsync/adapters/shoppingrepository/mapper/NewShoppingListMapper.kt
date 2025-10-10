package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.NewShoppingCategoryMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.NewShoppingList

/**
 * Mapper object for converting [NewShoppingList] to [ShoppingListEntity].
 */
object NewShoppingListMapper {

    /**
     * Converts a [NewShoppingList] to a [ShoppingListEntity].
     *
     * @receiver NewShoppingList The new shopping list to convert.
     * @return ShoppingListEntity The converted shopping list entity.
     */
    fun NewShoppingList.toEntity() = ShoppingListEntity(null, name, content.map { it.toEntity() })
}
