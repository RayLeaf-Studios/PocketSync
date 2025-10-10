package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.NewShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingCategoryDto
import com.rayleaf.pocketsync.core.model.NewShoppingCategory

/**
 * Mapper object for converting between [NewShoppingCategory] and [NewShoppingCategoryDto].
 */
object NewShoppingCategoryMapper {

    /**
     * Converts a [NewShoppingCategoryDto] to a [NewShoppingCategory].
     *
     * @receiver NewShoppingCategoryDto The new shopping category DTO to convert.
     * @return NewShoppingCategory The converted new shopping category.
     */
    fun NewShoppingCategoryDto.toCore() = NewShoppingCategory(name, items.map { it.toCore() })
}
