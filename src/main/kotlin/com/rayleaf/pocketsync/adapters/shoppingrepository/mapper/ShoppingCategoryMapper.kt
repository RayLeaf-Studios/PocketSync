package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingCategoryEntity
import com.rayleaf.pocketsync.core.model.ShoppingCategory

/**
 * Mapper object for converting between different representations of shopping categories.
 */
object ShoppingCategoryMapper {

    /**
     * Converts a [ShoppingCategory] to a [ShoppingCategoryEntity].
     *
     * @receiver ShoppingCategory The shopping category to convert.
     * @return ShoppingCategoryEntity The converted shopping category entity.
     */
    fun ShoppingCategory.toEntity() = ShoppingCategoryEntity(
        name = name,
        items = items.map { it.toEntity() }
    )

    /**
     * Converts a [ShoppingCategoryEntity] to a [ShoppingCategory].
     *
     * @receiver ShoppingCategoryEntity The shopping category entity to convert.
     * @return ShoppingCategory The converted shopping category.
     */
    fun ShoppingCategoryEntity.toCore() = ShoppingCategory(
        name = name,
        items = items.map { it.toCore() }
    )
}
