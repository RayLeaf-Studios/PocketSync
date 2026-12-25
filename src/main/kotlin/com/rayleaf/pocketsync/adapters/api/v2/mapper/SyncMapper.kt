package com.rayleaf.pocketsync.adapters.api.v2.mapper

import com.rayleaf.pocketsync.adapters.api.v2.mapper.CrdtFieldMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v2.mapper.CrdtFieldMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v2.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v2.mapper.ShoppingItemMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v2.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v2.model.SyncRequestDto
import com.rayleaf.pocketsync.adapters.api.v2.model.SyncResponseDto
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingListChanges
import com.rayleaf.pocketsync.core.model.SyncResult

/**
 * Mapper for converting the requests and responses of a sync to and from the core model.
 */
object SyncMapper {

    /**
     * Mapper function to convert [NewShoppingListDto] to [ShoppingList].
     * If the same item id occurs more than once, the occurrences are merged.
     *
     * @param id The id of the shopping list, taken from the path of the request.
     */
    fun NewShoppingListDto.toCore(id: String): ShoppingList =
        ShoppingList(id, name.toCore(), categoryOrder?.toCore(), emptyMap())
            .merge(ShoppingListChanges(items = items.map { it.toCore() }))

    /**
     * Mapper function to convert [SyncRequestDto] to [ShoppingListChanges].
     */
    fun SyncRequestDto.toCore() = ShoppingListChanges(
        name = name?.toCore(),
        categoryOrder = categoryOrder?.toCore(),
        items = items.map { it.toCore() },
    )

    /**
     * Mapper function to convert [SyncResult] to [SyncResponseDto].
     */
    fun SyncResult.toDto() = SyncResponseDto(
        cursor = cursor,
        serverTime = serverTime,
        name = name.toDto(),
        categoryOrder = categoryOrder?.toDto(),
        items = items.map { it.toDto() },
    )
}
