package com.rayleaf.pocketsync.data.shoppingrepository

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem

interface ShoppingRepository {

    fun createItem(newShoppingItem: NewShoppingItem): ShoppingItem

    fun getItems(): List<ShoppingItem>
}