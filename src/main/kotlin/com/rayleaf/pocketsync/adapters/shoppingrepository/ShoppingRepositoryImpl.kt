package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.mongodb.MongoException
import com.mongodb.client.model.Filters
import com.mongodb.kotlin.client.MongoClient
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingItemEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.common.errors.EnvVarError
import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.common.exceptions.CommonNotFoundException
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import kotlinx.coroutines.runBlocking
import org.bson.BsonValue
import org.koin.core.annotation.Single

private val log = KtorSimpleLogger("com.rayleaf.pocketsync.adapters.shoppingrepository.ShoppingRepositoryImpl")

/**
 * A simple implementation of [ShoppingRepository] using couch db
 * and its rest api for data persistence.
 */
@Single(binds = [ShoppingRepository::class], createdAtStart = true)
class ShoppingRepositoryImpl : ShoppingRepository {
    private val dbUrl = System.getenv("DB_URL") ?: throw EnvVarError("DB_URL is not set")
    private val dbName = System.getenv("DB_NAME") ?: throw EnvVarError("DB_NAME is not set")

    private val db = MongoClient.create(dbUrl).getDatabase(dbName)
    private val shoppingListCollection = db.getCollection<ShoppingListEntity>("shopping_lists")

    override fun createItem(listId: String, newShoppingItem: NewShoppingItem): ShoppingItem =
        runBlocking {

            return@runBlocking ShoppingItemEntity(
                name = CrdtField("test"),
                suggestedUnit = CrdtField("suggested_unit"),
                amount = CrdtField(30f),
                unit = CrdtField("suggested_unit"),
                checked = CrdtField(false)
            ).toCore()
        }

    override fun createList(list: ShoppingList): ShoppingList =
        runBlocking {
            val listEntity = list.toEntity()

            val insertResult = try {
                shoppingListCollection.insertOne(listEntity)
            } catch (e: MongoException) {
                log.error("Failed to insert shopping list: ${e.message}")
                throw CommonBadRequestException()
            }

            return@runBlocking getEntity(insertResult.insertedId).toCore()
        }

    override fun getListByName(name: String): ShoppingList {
        TODO("Not yet implemented")
    }

    private fun getEntity(id: BsonValue?): ShoppingListEntity {
        return runBlocking {
            val entity = try {
                shoppingListCollection
                    .find<ShoppingListEntity>(Filters.eq("id", id))
                    .limit(1)
                    .first()
            } catch (e: MongoException) {
                log.error("Failed to find shopping list by id: ${e.message}")
                throw CommonNotFoundException()
            }

            return@runBlocking entity
        }
    }
}
