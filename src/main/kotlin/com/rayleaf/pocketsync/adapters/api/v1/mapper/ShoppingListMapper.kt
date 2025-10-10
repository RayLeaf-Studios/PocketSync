package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingCategoryMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingListDto
import com.rayleaf.pocketsync.core.model.ShoppingList

/**
 * Mapper object for converting between [ShoppingList] and [ShoppingListDto].
 */
object ShoppingListMapper {

    /**
     * Converts a [ShoppingList] to a [ShoppingListDto].
     *
     * @receiver ShoppingList The shopping list to convert.
     * @return ShoppingListDto The converted shopping list DTO.
     */
    fun ShoppingList.toDto() = ShoppingListDto(id, name, content.map { it.toDto() })

    /**
     * Converts a collection of [ShoppingList] to a list of [ShoppingListDto].
     *
     * @receiver Collection<ShoppingList> The collection of shopping lists to convert.
     * @return List<ShoppingListDto> The converted list of shopping list DTOs.
     */
    fun Collection<ShoppingList>.toDto() = map { it.toDto() }

    /**
     * Converts a [ShoppingListDto] to a [ShoppingList].
     *
     * @receiver ShoppingListDto The shopping list DTO to convert.
     * @return ShoppingList The converted shopping list.
     */
    fun ShoppingListDto.toCore() = ShoppingList(id, name, content.map { it.toCore() })
}
