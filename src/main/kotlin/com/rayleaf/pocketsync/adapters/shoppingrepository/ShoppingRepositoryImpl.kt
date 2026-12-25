package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.mongodb.ErrorCategory
import com.mongodb.MongoWriteException
import com.mongodb.client.model.Filters.and
import com.mongodb.client.model.Filters.eq
import com.rayleaf.pocketsync.adapters.mongo.MongoConnection
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.core.model.StoredShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import org.koin.core.annotation.Single

/**
 * Implementation of [ShoppingRepository] that keeps every shopping list as one MongoDB document.
 *
 * Reading, inserting, replacing and deleting each touch exactly one document, so every operation is atomic
 * without transactions. [replaceList] names the version it expects in its filter; MongoDB then applies the
 * write only if no other request changed the document first.
 */
@Single(binds = [ShoppingRepository::class])
class ShoppingRepositoryImpl(connection: MongoConnection) : ShoppingRepository {
    private val shoppingListCollection = connection.database.getCollection<ShoppingListEntity>(COLLECTION)

    override fun findList(id: String): StoredShoppingList? =
        shoppingListCollection.find(eq(ID, id)).firstOrNull()?.toCore()

    override fun insertList(list: StoredShoppingList): Boolean = try {
        shoppingListCollection.insertOne(list.toEntity())
        true
    } catch (e: MongoWriteException) {
        if (e.error.category != ErrorCategory.DUPLICATE_KEY) throw e
        false
    }

    override fun replaceList(list: StoredShoppingList, expectedVersion: Long): Boolean {
        val unchanged = and(eq(ID, list.list.id), eq(ShoppingListEntity::version.name, expectedVersion))

        return shoppingListCollection.replaceOne(unchanged, list.toEntity()).matchedCount == 1L
    }

    override fun deleteList(id: String): Boolean =
        shoppingListCollection.deleteOne(eq(ID, id)).deletedCount == 1L

    private companion object {
        /**
         * Not `shopping_lists`: that collection holds the documents of API v1, which have another shape.
         */
        const val COLLECTION = "shopping_lists_v2"
        const val ID = "_id"
    }
}
