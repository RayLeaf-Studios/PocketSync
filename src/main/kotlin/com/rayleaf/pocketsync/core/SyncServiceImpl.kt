package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateShoppingListName
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import org.koin.core.annotation.Single

@Single(binds = [SyncService::class])
class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingList(list: ShoppingList): ShoppingList {
        validateShoppingListName(list.name)

        shoppingRepository.createList(list)

        return ShoppingList("Default List", emptyList())
    }

    override fun getShoppingList(name: String): ShoppingList {
        return ShoppingList("Default List", emptyList())
    }
}
