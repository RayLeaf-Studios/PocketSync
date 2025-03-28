package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository

class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingItemToList(listId: String, item: NewShoppingItem): ShoppingItem {
        return shoppingRepository.createItem(listId, item)
    }

    override fun getShoppingItems(listId: String): List<ShoppingItem> {
        return shoppingRepository.getItems(listId)
    }

    override fun createShoppingList(listName: String): ShoppingList {
        return shoppingRepository.createList(listName)
    }
}