package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.mongodb.ErrorCategory
import com.mongodb.MongoWriteException
import com.mongodb.client.model.Filters.and
import com.mongodb.client.model.Filters.eq
import com.mongodb.kotlin.client.MongoClient
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.common.errors.EnvVarError
import com.rayleaf.pocketsync.core.model.StoredShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import org.bson.Document
import org.koin.core.annotation.Single

private val log = KtorSimpleLogger(ShoppingRepository::class.java.packageName)

/**
 * Implementation of [ShoppingRepository] that keeps every shopping list as one MongoDB document.
 *
 * Reading, inserting, replacing and deleting each touch exactly one document, so every operation is atomic
 * without transactions. [replaceList] names the version it expects in its filter; MongoDB then applies the
 * write only if no other request changed the document first.
 */
@Single(binds = [ShoppingRepository::class])
class ShoppingRepositoryImpl : ShoppingRepository {
    private val dbUrl = System.getenv("DB_URL") ?: throw EnvVarError("DB_URL is not set")
    private val dbUser = System.getenv("DB_USER") ?: throw EnvVarError("DB_USER is not set")
    private val dbPassword = System.getenv("DB_PASSWORD") ?: throw EnvVarError("DB_PASSWORD is not set")
    private val dbName = System.getenv("DB_NAME") ?: throw EnvVarError("DB_NAME is not set")

    private val db = MongoClient.create("mongodb://$dbUser:$dbPassword@$dbUrl").getDatabase(dbName)
    private val shoppingListCollection = db.getCollection<ShoppingListEntity>(COLLECTION)

    init {
        db.runCommand(Document("ping", 1))
        log.info("Connected to MongoDB at $dbUrl, using database '$dbName'")
    }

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
