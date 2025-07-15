package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.CrdtFieldMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.CrdtFieldMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingItemDto
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Mapper for converting between [ShoppingItemDto] and [ShoppingItem].
 */
object ShoppingItemMapper {

    /**
     * Mapper functions to convert [ShoppingItemDto] to [ShoppingItem].
     */
    fun ShoppingItemDto.toCore() = ShoppingItem(
        name.toCore(),
        suggestedUnit.toCore(),
        amount.toCore(),
        unit.toCore(),
        checked.toCore()
    )

    /**
     * Mapper functions to convert [ShoppingItem] to [ShoppingItemDto].
     */
    fun ShoppingItem.toDto() = ShoppingItemDto(
        name.toDto(),
        suggestedUnit.toDto(),
        amount.toDto(),
        unit.toDto(),
        checked.toDto()
    )
}
