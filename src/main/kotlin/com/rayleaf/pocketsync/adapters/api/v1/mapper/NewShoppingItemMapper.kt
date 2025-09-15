package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.model.CrdtFieldDto
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingItemDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingItemDto
import com.rayleaf.pocketsync.core.model.NewShoppingItem

/**
 * Mapper for converting between [NewShoppingItemDto] and [ShoppingItemDto].
 */
object NewShoppingItemMapper {

    /**
     * Mapper functions to convert [NewShoppingItemDto] to [ShoppingItemDto].
     */
    fun NewShoppingItemDto.toItem() = ShoppingItemDto(
        name = CrdtFieldDto(name),
        amount = CrdtFieldDto(amount),
        unit = CrdtFieldDto(unit),
        checked = CrdtFieldDto(checked),
        suggestedUnit = CrdtFieldDto(suggestedUnit),
    )

    /**
     * Mapper function to convert [NewShoppingItemDto] to [NewShoppingItem].
     */
    fun NewShoppingItemDto.toCore() = NewShoppingItem(
        name = name ?: "",
        amount = amount,
        unit = unit,
        checked = checked,
        suggestedUnit = suggestedUnit,
    )
}
