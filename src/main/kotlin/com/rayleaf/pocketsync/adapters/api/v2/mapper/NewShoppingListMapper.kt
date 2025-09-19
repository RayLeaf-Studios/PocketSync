package com.rayleaf.pocketsync.adapters.api.v2.mapper

import com.rayleaf.pocketsync.adapters.api.v2.mapper.NewShoppingCategoryMapper.toCategoryDto
import com.rayleaf.pocketsync.adapters.api.v2.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v2.model.ShoppingListDto

/**
 * Mapper for converting between [NewShoppingListDto] and [ShoppingListDto].
 */
object NewShoppingListMapper {

    /**
     * Mapper functions to convert [NewShoppingListDto] to [ShoppingListDto].
     */
    fun NewShoppingListDto.toListDto() = ShoppingListDto("", name, list.map { it.toCategoryDto() })
}
