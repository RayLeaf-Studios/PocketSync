package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateShoppingListName
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import org.koin.core.annotation.Single

val log = KtorSimpleLogger(SyncServiceImpl::class.java.packageName)

/**
 * Implementation of the SyncService interface for managing shopping lists.
 *
 * @property shoppingRepository The repository for accessing and managing shopping lists.
 */
@Single(binds = [SyncService::class])
class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingList(list: ShoppingList): ShoppingList {
        validateShoppingListName(list.name)

        if (shoppingRepository.isListNameTaken(list.name)) {
            log.error("Shopping list with name '${list.name}' already exists")
            throw CommonBadRequestException()
        }

        return shoppingRepository.createList(list)
    }

    override fun addShoppingItem(listId: String, item: NewShoppingItem, category: String): ShoppingItem {
        return shoppingRepository.createItem(listId, item, category)
    }

    override fun getShoppingLists(name: String): Collection<ShoppingList> {
        validateShoppingListName(name)

        return shoppingRepository.getListsByName(name)
    }

    override fun doesShoppingListExist(idOrName: String): Boolean {
        val isNameTaken = shoppingRepository.isListNameTaken(idOrName)
        val doesIdExist = shoppingRepository.doesListExistById(idOrName)

        return isNameTaken || doesIdExist
    }

    override fun deleteShoppingList(id: String) {
        shoppingRepository.deleteList(id)
    }

    override fun deleteShoppingItemLegacy(listId: String, category: String, item: ShoppingItem) {
        shoppingRepository.deleteShoppingItemLegacy(listId, category, item)
    }
}
