package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem

/**
 * Mapper object for converting between different representations of new shopping items.
 */
object NewShoppingItemMapper {

    /**
     * Converts a [NewShoppingItem] to a [ShoppingItemEntity].
     *
     * @receiver NewShoppingItem The new shopping item to convert.
     * @return ShoppingItemEntity The converted shopping item entity.
     */
    fun NewShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
        name = CrdtField(name),
        suggestedUnit = CrdtField(suggestedUnit),
        amount = CrdtField(amount),
        checked = CrdtField(checked),
        unit = CrdtField(unit),
    )
}
