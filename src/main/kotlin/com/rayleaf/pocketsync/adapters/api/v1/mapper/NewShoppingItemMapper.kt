package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.model.CrdtFieldDto
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingItemDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingItemDto

/**
 * Mapper for converting between [NewShoppingItemDto] and [ShoppingItemDto].
 */
object NewShoppingItemMapper {

    /**
     * Mapper functions to convert [NewShoppingItemDto] to [ShoppingItemDto].
     */
    fun NewShoppingItemDto.toItem(): ShoppingItemDto =
        ShoppingItemDto(
            name = CrdtFieldDto(name),
            amount = CrdtFieldDto(amount),
            unit = CrdtFieldDto(unit),
            checked = CrdtFieldDto(checked),
            suggestedUnit = CrdtFieldDto(suggestedUnit),
        )
}
