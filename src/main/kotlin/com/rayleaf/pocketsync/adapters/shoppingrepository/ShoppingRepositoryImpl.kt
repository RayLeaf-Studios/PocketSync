package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import org.jetbrains.exposed.sql.transactions.transaction

class ShoppingRepositoryImpl : ShoppingRepository {
    override fun createItem(newItem: NewShoppingItem): ShoppingItem {
        return transaction {
            ShoppingItemEntity.new {
                name = newItem.name
                tag = newItem.tag
                unit = newItem.unit
                suggestedUnit = newItem.suggestedUnit
                amount = newItem.amount
            }.toShoppingItem()
        }
    }

    override fun getItems(): List<ShoppingItem> {
        return transaction {
            ShoppingItemEntity.all().map { it.toShoppingItem() }
        }
    }
}