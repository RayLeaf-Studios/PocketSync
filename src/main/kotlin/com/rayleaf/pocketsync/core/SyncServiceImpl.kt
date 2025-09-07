package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateShoppingListName
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import org.koin.core.annotation.Single

/**
 * Implementation of the SyncService interface for managing shopping lists.
 *
 * @property shoppingRepository The repository for accessing and managing shopping lists.
 */
@Single(binds = [SyncService::class])
class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingList(list: ShoppingList): ShoppingList {
        validateShoppingListName(list.name)

        val lists = shoppingRepository.getListsByName(list.name)
        if (lists.isNotEmpty()) // todo better duplication handling; check for exact names; maybe try to track counts
            list.name = "${list.name} (${lists.size + 1})"

        return shoppingRepository.createList(list)
    }

    override fun getShoppingLists(name: String): Collection<ShoppingList> {
        validateShoppingListName(name)

        return shoppingRepository.getListsByName(name)
    }

    override fun deleteShoppingList(id: String) {
        shoppingRepository.deleteList(id)
    }
}
