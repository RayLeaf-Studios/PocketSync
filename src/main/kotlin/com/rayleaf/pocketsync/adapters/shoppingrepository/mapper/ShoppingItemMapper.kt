package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.SimpleShoppingItemEntity
import com.rayleaf.pocketsync.core.model.ShoppingItem
import org.bson.types.ObjectId

/**
 * Mapper for converting between [ShoppingItem] and [ShoppingItemEntity].
 */
object ShoppingItemMapper {

    /**
     * Mapper functions to convert [ShoppingItem] to [ShoppingItemEntity].
     */
    fun ShoppingItem.toEntity() = ShoppingItemEntity(
        id = ObjectId(id),
        name = name,
        suggestedUnit = suggestedUnit,
        amount = amount,
        checked = checked,
        unit = unit
    )

    /**
     * Mapper functions to convert [ShoppingItem] to [SimpleShoppingItemEntity].
     * This is used for simple data transfers where CRDT fields are not required.
     */
    fun ShoppingItem.toSimpleEntity() = SimpleShoppingItemEntity(
        name = name.value,
        suggestedUnit = suggestedUnit.value,
        amount = amount.value,
        checked = checked.value,
        unit = unit.value
    )

    /**
     * Mapper functions to convert [ShoppingItemEntity] to [ShoppingItem].
     */
    fun ShoppingItemEntity.toCore() = ShoppingItem(
        id = id!!.toHexString(),
        name = name,
        suggestedUnit = suggestedUnit,
        amount = amount,
        unit = unit,
        checked = checked,
    )
}
