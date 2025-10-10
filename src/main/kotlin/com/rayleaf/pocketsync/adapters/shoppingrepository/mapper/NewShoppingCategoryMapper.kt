package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.NewShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingCategoryEntity
import com.rayleaf.pocketsync.core.model.NewShoppingCategory

/**
 * Mapper object for converting [NewShoppingCategory] to [ShoppingCategoryEntity].
 */
object NewShoppingCategoryMapper {

    /**
     * Converts a [NewShoppingCategory] to a [ShoppingCategoryEntity].
     *
     * @receiver NewShoppingCategory The new shopping category to convert.
     * @return ShoppingCategoryEntity The converted shopping category entity.
     */
    fun NewShoppingCategory.toEntity() = ShoppingCategoryEntity(name, items.map { it.toEntity() })
}
