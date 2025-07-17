package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Mapper for converting between [ShoppingItem] and [ShoppingItemEntity].
 */
object ShoppingItemMapper {

    /**
     * Mapper functions to convert [ShoppingItem] to [ShoppingItemEntity].
     */
    fun ShoppingItem.toEntity() = ShoppingItemEntity(
        name = name,
        suggestedUnit = suggestedUnit,
        amount = amount,
        checked = checked,
        unit = unit
    )

    /**
     * Mapper functions to convert [ShoppingItemEntity] to [ShoppingItem].
     */
    fun ShoppingItemEntity.toCore(): ShoppingItem {
        return ShoppingItem(
            name = name,
            suggestedUnit = suggestedUnit,
            amount = amount,
            unit = unit,
            checked = checked,
        )
    }
}
