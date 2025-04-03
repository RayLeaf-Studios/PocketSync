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

    override fun updateItem(item: ShoppingItem): ShoppingItem {
        val storedItem = shoppingRepository.getItem(item.listId, item.id)

        val mergedItem = ShoppingItem(
            storedItem.id,
            storedItem.name.merge(item.name),
            storedItem.tag.merge(item.tag),
            storedItem.suggestedUnit.merge(item.suggestedUnit),
            storedItem.amount.merge(item.amount),
            storedItem.unit.merge(item.unit),
            storedItem.checked.merge(item.checked),
            storedItem.listId
        )

        return shoppingRepository.saveItem(mergedItem)
    }

}