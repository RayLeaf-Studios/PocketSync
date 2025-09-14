package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.mongodb.MongoException
import com.mongodb.client.model.Filters.eq
import com.mongodb.client.model.Filters.regex
import com.mongodb.client.model.Indexes
import com.mongodb.kotlin.client.MongoClient
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.common.errors.EnvVarError
import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.common.exceptions.CommonInternalServerException
import com.rayleaf.pocketsync.common.exceptions.CommonNotFoundException
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import kotlinx.coroutines.runBlocking
import org.bson.BsonObjectId
import org.bson.types.ObjectId
import org.koin.core.annotation.Single

private val log = KtorSimpleLogger(ShoppingRepository::class.java.packageName)

/**
 * Implementation of [ShoppingRepository] that interacts with MongoDB to manage shopping lists and items.
 * It provides methods to create shopping items and lists, and retrieve lists by name.
 */
@Single(binds = [ShoppingRepository::class], createdAtStart = true)
class ShoppingRepositoryImpl : ShoppingRepository {
    private val dbUrl = System.getenv("DB_URL") ?: throw EnvVarError("DB_URL is not set")
    private val dbUser = System.getenv("DB_USER") ?: throw EnvVarError("DB_USER is not set")
    private val dbPassword = System.getenv("DB_PASSWORD") ?: throw EnvVarError("DB_PASSWORD is not set")
    private val dbName = System.getenv("DB_NAME") ?: throw EnvVarError("DB_NAME is not set")

    private val db = MongoClient.create("mongodb://$dbUser:$dbPassword@$dbUrl").getDatabase(dbName)
    private val shoppingListCollection = db.getCollection<ShoppingListEntity>("shopping_lists")

    init {
        // Create an index on the name field for faster lookups
        shoppingListCollection.createIndex(Indexes.ascending(ShoppingListEntity::name.name))
        log.info("Connected to MongoDB at $dbUrl, using database '$dbName'")
    }

    override fun createItem(listId: String, newShoppingItem: NewShoppingItem): ShoppingItem {
        TODO("Not yet implemented")
    }

    override fun createList(list: ShoppingList): ShoppingList =
        runBlocking {
            val listEntity = list.toEntity()

            val insertResult = try {
                shoppingListCollection.insertOne(listEntity)
                    .apply {
                        if (insertedId != null) return@apply

                        log.error("Insert operation did not return an ID")
                        throw CommonInternalServerException("Insert operation did not return an ID")
                    }
            } catch (e: MongoException) {
                log.error("Failed to insert shopping list: ${e.message}")
                throw CommonBadRequestException()
            }

            return@runBlocking getEntity(insertResult.insertedId!!.asObjectId()).toCore()
        }

    override fun getListsByName(name: String): Collection<ShoppingList> =
        runBlocking {
            val lists = try {
                val regex = Regex(name, RegexOption.IGNORE_CASE)

                shoppingListCollection
                    .find<ShoppingListEntity>(
                        regex(ShoppingListEntity::name.name, regex.pattern)
                    )
                    .limit(10)
                    .toList()
            } catch (e: MongoException) {
                log.error("Failed to find shopping lists by name: ${e.message}")
                throw CommonNotFoundException()
            }

            return@runBlocking lists.map { it.toCore() }
        }

    override fun isListNameTaken(name: String): Boolean =
        runBlocking {
            val result = shoppingListCollection
                .find(eq(ShoppingListEntity::name.name, name))
                .firstOrNull()

            return@runBlocking result != null
        }

    override fun deleteList(id: String) =
        runBlocking {
            try {
                val deleteResult = shoppingListCollection.deleteOne(eq("_id", ObjectId(id)))
                if (deleteResult.deletedCount == 0L) {
                    log.warn("No shopping list found with id: $id")
                    throw CommonNotFoundException()
                }
            } catch (_: IllegalArgumentException) {
                log.error("Invalid ObjectId format for id: $id")
                throw CommonBadRequestException("Invalid id format")
            } catch (e: MongoException) {
                log.error("Failed to delete shopping list: ${e.message}")
                throw CommonInternalServerException("Failed to delete shopping list")
            }
        }

    private fun getEntity(id: BsonObjectId): ShoppingListEntity =
        runBlocking {
            val entity = try {
                shoppingListCollection
                    .find<ShoppingListEntity>(eq("_id", id.value))
                    .limit(1)
                    .first()
            } catch (e: MongoException) {
                log.error("Failed to find shopping list by id: ${e.message}")
                throw CommonNotFoundException()
            }

            return@runBlocking entity
        }
}
