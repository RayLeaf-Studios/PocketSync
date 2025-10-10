package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.NewShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingListDto
import com.rayleaf.pocketsync.core.model.NewShoppingList

/**
 * Mapper object for converting between [NewShoppingList] and [NewShoppingListDto].
 */
object NewShoppingListMapper {

    /**
     * Converts a [NewShoppingListDto] to a [NewShoppingList].
     *
     * @receiver NewShoppingListDto The new shopping list DTO to convert.
     * @return NewShoppingList The converted new shopping list.
     */
    fun NewShoppingListDto.toCore() = NewShoppingList(name, content.map { it.toCore() })
}
