package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.FieldMapper.toRequiredCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.ItemSyncState
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.StoredShoppingList

/**
 * Mapper object for converting between StoredShoppingList and ShoppingListEntity.
 */
object ShoppingListMapper {

    /**
     * Converts a StoredShoppingList to a ShoppingListEntity.
     *
     * @receiver StoredShoppingList The stored shopping list to convert.
     * @return ShoppingListEntity The converted shopping list entity.
     */
    fun StoredShoppingList.toEntity() = ShoppingListEntity(
        id = list.id,
        version = version,
        purgedThrough = purgedThrough,
        name = list.name.toEntity(),
        categoryOrder = list.categoryOrder?.toEntity(),
        items = list.items.mapValues { (id, item) -> item.toEntity(itemStates.getValue(id)) },
    )

    /**
     * Converts a ShoppingListEntity to a StoredShoppingList.
     *
     * @receiver ShoppingListEntity The shopping list entity to convert.
     * @return StoredShoppingList The converted stored shopping list.
     */
    fun ShoppingListEntity.toCore() = StoredShoppingList(
        list = ShoppingList(
            id = id,
            name = name.toRequiredCore(),
            categoryOrder = categoryOrder?.toCore(),
            items = items.mapValues { (id, item) -> item.toCore(id) },
        ),
        version = version,
        purgedThrough = purgedThrough,
        itemStates = items.mapValues { (_, item) -> ItemSyncState(item.version, item.changedAt) },
    )
}
