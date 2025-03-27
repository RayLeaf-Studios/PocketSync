package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.NewShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository

class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingItem(item: NewShoppingItem): ShoppingItem {
        return shoppingRepository.createItem(item)
    }

    override fun getShoppingItems(): List<ShoppingItem> {
        return shoppingRepository.getItems()
    }

    override fun getShoppingItemById(id: String): ShoppingItem {
        val shoppingItem = shoppingRepository.getItemById(id)
        if (shoppingItem == null) throw Exception("Item not found with id: $id")

        return shoppingItem
    }

    override fun createShoppingList(newList: NewShoppingList): ShoppingList {
        return shoppingRepository.createList(newList)
    }
}