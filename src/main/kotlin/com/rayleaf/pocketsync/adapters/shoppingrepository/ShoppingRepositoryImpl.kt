package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.*
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.java.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/**
 * A simple implementation of [ShoppingRepository] using couch db
 * and its rest api for data persistence.
 */
class ShoppingRepositoryImpl : ShoppingRepository {
    private val baseUrl = System.getenv("DB_URL")

    private val client = HttpClient(Java) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }

    override fun createItem(listId: String, newItem: NewShoppingItem): ShoppingItem =
        runBlocking<ShoppingItem> {
            val createResponse = client.post(baseUrl) {
                contentType(ContentType.Application.Json)
                setBody<NewShoppingItemEntity>(newItem.toEntity())
            }.body<CreationResponse>()

            val docResponse = client.get("$baseUrl/${createResponse.id}") {
                contentType(ContentType.Application.Json)
            }

            val shoppingItem = docResponse.body<ShoppingItemEntity>()

            return@runBlocking shoppingItem.toCore()
        }

    override fun getItems(listId: String): List<ShoppingItem> =
        runBlocking<List<ShoppingItem>> {
            val docResponse = client.post("$baseUrl/_find") {
                contentType(ContentType.Application.Json)
                setBody(
                    """
                    {
                        "selector": {
                            "listId": "$listId"
                        }
                    }
                    """.trimIndent()
                )
            }

            val shoppingItems = docResponse.body<QueryResponse>().docs

            return@runBlocking shoppingItems.map { it.toCore() }
        }

    override fun saveItem(shoppingItem: ShoppingItem): ShoppingItem =
        runBlocking {
            return@runBlocking getItem(shoppingItem.listId, shoppingItem.id)
        }

    override fun createList(listName: String): ShoppingList =
        runBlocking<ShoppingList> {
            val createResponse = client.post(baseUrl) {
                contentType(ContentType.Application.Json)
                setBody(
                    """
                    {
                        "name": "$listName"
                    }
                    """.trimIndent()
                )
            }.body<CreationResponse>()

            return@runBlocking ShoppingList(
                id = createResponse.id,
                name = listName
            )
        }

    override fun getItem(listId: String, itemId: String): ShoppingItem =
        runBlocking {
            return@runBlocking ShoppingItem(
                id = "20",
                name = CrdtField("test"),
                tag = CrdtField("test"),
                suggestedUnit = CrdtField("test"),
                amount = CrdtField(9f),
                unit = CrdtField("test"),
                checked = CrdtField(false),
                listId = "abc"
            )
        }
}