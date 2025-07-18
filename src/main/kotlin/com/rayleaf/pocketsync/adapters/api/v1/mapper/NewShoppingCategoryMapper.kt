package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.NewShoppingItemMapper.toItem
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingCategoryDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingCategoryDto

/**
 * Mapper for converting between [NewShoppingCategoryDto] and [ShoppingCategoryDto].
 */
object NewShoppingCategoryMapper {

    /**
     * Mapper function to convert [NewShoppingCategoryDto] to [ShoppingCategoryDto].
     */
    fun NewShoppingCategoryDto.toCategoryDto() = ShoppingCategoryDto(name, items.map { it.toItem() })
}
