package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.mongodb.MongoException
import com.mongodb.client.model.Filters.and
import com.mongodb.client.model.Filters.eq
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Updates
import com.mongodb.kotlin.client.MongoClient
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.NewShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.NewShoppingListMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingItemMapper.toSimpleEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingCategoryEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.ShoppingListEntity
import com.rayleaf.pocketsync.common.errors.EnvVarError
import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.common.exceptions.CommonInternalServerException
import com.rayleaf.pocketsync.common.exceptions.CommonNotFoundException
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.NewShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import org.bson.Document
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

    override fun createItem(listId: String, shoppingItem: NewShoppingItem, category: String): ShoppingItem {
        val itemEntity = shoppingItem.toEntity()

        try {
            val hasCat = shoppingListCollection.find(
                and(
                    eq("_id", ObjectId(listId)),
                    eq("content.name", category)
                )
            ).firstOrNull() != null

            if (!hasCat) {
                shoppingListCollection.updateOne(
                    eq("_id", ObjectId(listId)),
                    Updates.push("content", ShoppingCategoryEntity(name = category))
                )
            }

            shoppingListCollection.updateOne(
                and(
                    eq("_id", ObjectId(listId)),
                    eq("content.name", category)
                ),
                Updates.push("content.$.items", itemEntity),
            )
        } catch (_: IllegalArgumentException) {
            log.error("Invalid ObjectId format for listId: $listId")
            throw CommonBadRequestException()
        } catch (e: MongoException) {
            log.error("Failed to add item to shopping list: ${e.message}")
            throw CommonInternalServerException()
        }

        return itemEntity.toCore()
    }

    override fun createList(list: NewShoppingList): ShoppingList {
        val listEntity = list.toEntity()

        val insertResult = try {
            shoppingListCollection.insertOne(listEntity)
                .apply {
                    if (insertedId != null) return@apply

                    log.error("Insert operation did not return an ID")
                    throw CommonInternalServerException()
                }
        } catch (e: MongoException) {
            log.error("Failed to insert shopping list: ${e.message}")
            throw CommonBadRequestException()
        }

        return getEntity(insertResult.insertedId!!.asObjectId().value.toHexString()).toCore()
    }

    override fun getAllLists(): Collection<ShoppingList> {
        val lists = try {
            shoppingListCollection
                .find<ShoppingListEntity>()
                .toList()
        } catch (e: MongoException) {
            log.error("Failed to find shopping lists by name: ${e.message}")
            throw CommonNotFoundException()
        }

        return lists.map { it.toCore() }
    }

    override fun isListNameTaken(name: String): Boolean {
        val result = shoppingListCollection
            .find(eq(ShoppingListEntity::name.name, name))
            .firstOrNull()

        return result != null
    }

    override fun doesListExistById(id: String): Boolean {
        try {
            getEntity(id)

            return true
        } catch (_: CommonNotFoundException) {
            return false
        }
    }

    override fun deleteList(id: String) {
        try {
            val deleteResult = shoppingListCollection.deleteOne(eq("_id", ObjectId(id)))
            if (deleteResult.deletedCount == 0L) {
                log.warn("No shopping list found with id: $id")
                throw CommonNotFoundException()
            }
        } catch (_: IllegalArgumentException) {
            log.error("Invalid ObjectId format for id: $id")
            throw CommonBadRequestException()
        } catch (e: MongoException) {
            log.error("Failed to delete shopping list: ${e.message}")
            throw CommonInternalServerException()
        }
    }

    override fun deleteShoppingItem(listId: String, category: String, item: ShoppingItem) {
        val itemEntity = item.toSimpleEntity()
        val doc = Document("name.value", itemEntity.name)
            .append("suggestedUnit.value", itemEntity.suggestedUnit)
            .append("amount.value", itemEntity.amount)
            .append("checked.value", itemEntity.checked)
            .append("unit.value", itemEntity.unit)

        val filter = and(
            eq("_id", ObjectId(listId)),
            eq("content.name", category),
        )

        try {
            val deleteResult =
                shoppingListCollection.updateOne(filter, Updates.pull("content.$.items", doc))

            // If modifiedCount is not 0, an item was deleted successfully
            if (deleteResult.modifiedCount != 0L) return

            log.warn("No matching shopping item found in list $listId under category $category")
            throw CommonNotFoundException()
        } catch (e: MongoException) {
            log.error("Failed to delete shopping item: ${e.message}")
            throw CommonInternalServerException()
        }
    }

    override fun deleteCategory(listId: String, name: String) {
        val catDoc = Document("name", name)

        try {
            val deleteResult =
                shoppingListCollection.updateOne(eq("_id", ObjectId(listId)), Updates.pull("content", catDoc))

            // If modifiedCount is not 0, an item was deleted successfully
            if (deleteResult.modifiedCount != 0L) return

            log.warn("No matching category found in list $listId with name $name")
            throw CommonNotFoundException()
        } catch (e: MongoException) {
            log.error("Failed to delete shopping category: ${e.message}")
            throw CommonInternalServerException()
        }
    }

    override fun updateShoppingItem(
        listId: String,
        category: String,
        oldItem: ShoppingItem,
        newItem: ShoppingItem,
    ): ShoppingItem {
        val oldItemEntity = oldItem.toSimpleEntity()
        val newItemEntity = newItem.toEntity()

        val filter = and(
            eq("_id", ObjectId(listId)),
            eq("content.name", category)
        )

        val arrayFilter = and(
            eq("elem.name.value", oldItemEntity.name),
            eq("elem.suggestedUnit.value", oldItemEntity.suggestedUnit),
            eq("elem.amount.value", oldItemEntity.amount),
            eq("elem.checked.value", oldItemEntity.checked),
            eq("elem.unit.value", oldItemEntity.unit)
        )

        try {
            val updateResult = shoppingListCollection.updateOne(
                filter,
                Updates.set("content.$.items.$[elem]", newItemEntity),
                com.mongodb.client.model.UpdateOptions().arrayFilters(listOf(arrayFilter))
            )

            if (updateResult.modifiedCount == 0L) {
                log.warn("No matching shopping item found in list $listId under category $category")
                throw CommonNotFoundException()
            }
        } catch (e: MongoException) {
            log.error("Failed to update shopping item: $e")
            throw CommonInternalServerException()
        }

        return newItem
    }

    private fun getEntity(id: String): ShoppingListEntity {
        val entity = shoppingListCollection
            .find<ShoppingListEntity>(eq("_id", ObjectId(id)))
            .limit(1)
            .firstOrNull()

        if (entity == null) {
            log.error("No shopping list found with id: $id")
            throw CommonNotFoundException()
        }

        return entity
    }
}
