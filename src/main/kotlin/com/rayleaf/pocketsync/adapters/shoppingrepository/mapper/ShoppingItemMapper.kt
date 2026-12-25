package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toRequiredCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.core.model.ItemSyncState
import com.rayleaf.pocketsync.core.model.ShoppingItem

/**
 * Mapper object for converting between ShoppingItem and ShoppingItemEntity.
 */
object ShoppingItemMapper {

    /**
     * Converts a ShoppingItem to a ShoppingItemEntity.
     *
     * @receiver ShoppingItem The shopping item to convert.
     * @param state The server's bookkeeping for the item.
     * @return ShoppingItemEntity The converted shopping item entity.
     */
    fun ShoppingItem.toEntity(state: ItemSyncState) = ShoppingItemEntity(
        name = name.toEntity(),
        category = category.toEntity(),
        suggestedUnit = suggestedUnit.toEntity(),
        amount = amount.toEntity(),
        unit = unit.toEntity(),
        checked = checked.toEntity(),
        deleted = deleted.toEntity(),
        version = state.version,
        changedAt = state.changedAt,
    )

    /**
     * Converts a ShoppingItemEntity to a ShoppingItem.
     *
     * @receiver ShoppingItemEntity The shopping item entity to convert.
     * @param id The id of the item, which is the key the entity is stored under.
     * @return ShoppingItem The converted shopping item.
     */
    fun ShoppingItemEntity.toCore(id: String) = ShoppingItem(
        id = id,
        name = name.toRequiredCore(),
        category = category.toRequiredCore(),
        suggestedUnit = suggestedUnit.toCore(),
        amount = amount.toCore(),
        unit = unit.toCore(),
        checked = checked.toCore(),
        deleted = deleted.toCore(),
    )
}
