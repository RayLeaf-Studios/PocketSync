package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingItemDto
import com.rayleaf.pocketsync.core.model.NewShoppingItem

/**
 * Mapper object for converting [NewShoppingItemDto] to [NewShoppingItem].
 */
object NewShoppingItemMapper {

    /**
     * Converts a [NewShoppingItemDto] to a [NewShoppingItem].
     *
     * @receiver NewShoppingItemDto The new shopping item DTO to convert.
     * @return NewShoppingItem The converted new shopping item.
     */
    fun NewShoppingItemDto.toCore() = NewShoppingItem(name, suggestedUnit, amount, unit, checked)
}
