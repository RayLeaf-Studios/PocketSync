package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingCategoryDto
import com.rayleaf.pocketsync.core.model.ShoppingCategory

/**
 * Mapper for converting between [ShoppingCategoryDto] and [ShoppingCategory].
 */
object ShoppingCategoryMapper {

    /**
     * Mapper functions to convert [ShoppingCategoryDto] to [ShoppingCategory].
     */
    fun ShoppingCategoryDto.toCore() = ShoppingCategory(name, items.map { it.toCore() })

    /**
     * Mapper functions to convert [ShoppingCategory] to [ShoppingCategoryDto].
     */
    fun ShoppingCategory.toDto() = ShoppingCategoryDto(
        name,
        items.map { it.toDto() }
    )
}
