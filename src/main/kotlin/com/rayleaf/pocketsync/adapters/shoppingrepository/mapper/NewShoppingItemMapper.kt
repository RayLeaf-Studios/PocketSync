package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import org.bson.types.ObjectId

/**
 * Mapper object for converting [NewShoppingItem] to [ShoppingItemEntity].
 */
object NewShoppingItemMapper {

    /**
     * Converts a [NewShoppingItem] to a [ShoppingItemEntity].
     *
     * @receiver NewShoppingItem The new shopping item to convert.
     * @return ShoppingItemEntity The converted shopping item entity.
     */
    fun NewShoppingItem.toEntity() = ShoppingItemEntity(
        id = ObjectId(),
        name = CrdtField(name),
        suggestedUnit = CrdtField(suggestedUnit),
        amount = CrdtField(amount),
        unit = CrdtField(unit),
        checked = CrdtField(checked)
    )
}
