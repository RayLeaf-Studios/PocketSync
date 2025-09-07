package com.rayleaf.pocketsync.adapters.api.v1.mapper

import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingCategoryMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingCategoryMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingListDto
import com.rayleaf.pocketsync.core.model.ShoppingList

/**
 * Mapper for converting between [ShoppingListDto] and [ShoppingList].
 */
object ShoppingListMapper {

    /**
     * Mapper functions to convert [ShoppingListDto] to [ShoppingList].
     */
    fun ShoppingList.toDto() = ShoppingListDto(id, name, content.map { it.toDto() })

    /**
     * Mapper functions to convert a collection of [ShoppingList] to a collection of [ShoppingListDto].
     */
    fun Collection<ShoppingList>.toDto() = map { it.toDto() }

    /**
     * Mapper functions to convert [ShoppingList] to [ShoppingListDto].
     */
    fun ShoppingListDto.toCore() = ShoppingList(id, name, list.map { it.toCore() })
}
