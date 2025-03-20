package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem

interface SyncService {

    fun addShoppingItem(item: NewShoppingItem): ShoppingItem

    fun getShoppingItems(): List<ShoppingItem>
}