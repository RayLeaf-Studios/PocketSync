package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingItemDto
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Mapper object for converting between [ShoppingItem] and [ShoppingItemDto].
 */
object ShoppingItemMapper {

    /**
     * Converts a [ShoppingItemDto] to a [ShoppingItem].
     *
     * @receiver ShoppingItemDto The shopping item DTO to convert.
     * @return ShoppingItem The converted shopping item.
     */
    fun ShoppingItemDto.toCore() = ShoppingItem(
        id = id,
        name = CrdtField(name),
        suggestedUnit = CrdtField(suggestedUnit),
        amount = CrdtField(amount),
        unit = CrdtField(unit),
        checked = CrdtField(checked)
    )

    /**
     * Converts a [ShoppingItem] to a [ShoppingItemDto].
     *
     * @receiver ShoppingItem The shopping item to convert.
     * @return ShoppingItemDto The converted shopping item DTO.
     */
    fun ShoppingItem.toDto() = ShoppingItemDto(
        id = id,
        name = name.value,
        suggestedUnit = suggestedUnit.value,
        amount = amount.value,
        unit = unit.value,
        checked = checked.value
    )
}
