package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingCategoryDto
import com.rayleaf.pocketsync.core.model.ShoppingCategory

/**
 * Mapper object for converting between [ShoppingCategory] and [ShoppingCategoryDto].
 */
object ShoppingCategoryMapper {

    /**
     * Converts a [ShoppingCategoryDto] to a [ShoppingCategory].
     *
     * @receiver ShoppingCategoryDto The shopping category DTO to convert.
     * @return ShoppingCategory The converted shopping category.
     */
    fun ShoppingCategoryDto.toCore() = ShoppingCategory(name, items.map { it.toCore() })

    /**
     * Converts a [ShoppingCategory] to a [ShoppingCategoryDto].
     *
     * @receiver ShoppingCategory The shopping category to convert.
     * @return ShoppingCategoryDto The converted shopping category DTO.
     */
    fun ShoppingCategory.toDto() = ShoppingCategoryDto(name, items.map { it.toDto() })
}
