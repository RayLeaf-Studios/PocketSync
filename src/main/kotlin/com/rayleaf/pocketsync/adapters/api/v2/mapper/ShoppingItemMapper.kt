package com.rayleaf.pocketsync.adapters.api.v2.mapper

import com.rayleaf.pocketsync.adapters.api.v2.mapper.CrdtFieldMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v2.mapper.CrdtFieldMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v2.model.ShoppingItemDto
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Mapper for converting between [ShoppingItemDto] and [ShoppingItem].
 */
object ShoppingItemMapper {

    /**
     * Mapper functions to convert [ShoppingItemDto] to [ShoppingItem].
     */
    fun ShoppingItemDto.toCore() = ShoppingItem(
        id = id,
        name = name.toCore(),
        category = category.toCore(),
        suggestedUnit = suggestedUnit.toCore(),
        amount = amount.toCore(),
        unit = unit.toCore(),
        checked = checked.toCore(),
        deleted = deleted.toCore(),
    )

    /**
     * Mapper functions to convert [ShoppingItem] to [ShoppingItemDto].
     */
    fun ShoppingItem.toDto() = ShoppingItemDto(
        id = id,
        name = name.toDto(),
        category = category.toDto(),
        suggestedUnit = suggestedUnit.toDto(),
        amount = amount.toDto(),
        unit = unit.toDto(),
        checked = checked.toDto(),
        deleted = deleted.toDto(),
    )
}
