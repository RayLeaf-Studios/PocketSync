package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.data.shoppingrepository.ShoppingRepository

class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingItem(item: NewShoppingItem): ShoppingItem {
        return shoppingRepository.createItem(item)
    }

    override fun getShoppingItems(): List<ShoppingItem> {
        return shoppingRepository.getItems()
    }
}