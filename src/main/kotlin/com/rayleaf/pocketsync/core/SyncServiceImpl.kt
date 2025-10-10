package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.common.exceptions.CommonNotFoundException
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.NewShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateShoppingListName
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import org.koin.core.annotation.Single

val log = KtorSimpleLogger(SyncServiceImpl::class.java.canonicalName)

/**
 * Implementation of the SyncService interface for managing shopping lists.
 * @property shoppingRepository The repository for accessing and managing shopping lists.
 */
@Single(binds = [SyncService::class])
class SyncServiceImpl(private val shoppingRepository: ShoppingRepository) : SyncService {

    override fun addShoppingList(list: NewShoppingList): ShoppingList {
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

        val lists = shoppingRepository.getAllLists()
        val regex = "^${Regex.escape(name)}$".toRegex(RegexOption.IGNORE_CASE)
        val matchingLists = lists.filter { it.name.contains(regex) }

        return matchingLists
    }

    override fun getShoppingList(id: String): ShoppingList {
        val lists = shoppingRepository.getAllLists()
        val listById = lists.find { it.id == id }

        return listById ?: throw CommonNotFoundException("Shopping list with ID '$id' not found")
    }

    override fun doesShoppingListExist(idOrName: String): Boolean {
        val isNameTaken = shoppingRepository.isListNameTaken(idOrName)
        val doesIdExist = shoppingRepository.doesListExistById(idOrName)

        return isNameTaken || doesIdExist
    }

    override fun deleteShoppingList(id: String) {
        shoppingRepository.deleteList(id)
    }

    override fun deleteShoppingItem(listId: String, category: String, itemId: String) {
        shoppingRepository.deleteShoppingItem(listId, category, itemId)

        val list = getShoppingList(listId)
        list.content.filter { it.items.isEmpty() }
            .forEach { shoppingRepository.deleteCategory(listId, it.name) }
    }

    override fun updateShoppingItem(
        listId: String,
        category: String,
        oldItemId: String,
        newItem: ShoppingItem,
    ): ShoppingItem {
        val list = getShoppingList(listId)
        val categoryObj = list.content.find { it.name == category }
            ?: throw CommonBadRequestException("Category '$category' not found in list '${list.name}'")

        if (!categoryObj.items.any { it.id == oldItemId })
            throw CommonBadRequestException("Item '$oldItemId' not found in list '${list.name}'")

        newItem.id = oldItemId
        return shoppingRepository.updateShoppingItem(listId, category, oldItemId, newItem)
    }
}
