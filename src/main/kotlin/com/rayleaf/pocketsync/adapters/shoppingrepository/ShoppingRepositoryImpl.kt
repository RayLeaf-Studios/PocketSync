package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.*
import com.rayleaf.pocketsync.core.model.NewShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingItem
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

class ShoppingRepositoryImpl : ShoppingRepository {
    private val client = HttpClient(Java) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }

    override fun createItem(newItem: NewShoppingItem): ShoppingItem =
        runBlocking<ShoppingItem> {
            val createResponse = client.post("http://localhost:5984/pocket-sync") {
                contentType(ContentType.Application.Json)
                setBody<NewShoppingItemEntity>(newItem.toEntity())
            }.body<NewShoppingItemResponse>()

            val docResponse = client.get("http://localhost:5984/pocket-sync/${createResponse.id}") {
                contentType(ContentType.Application.Json)
            }

            val shoppingItem = docResponse.body<ShoppingItemEntity>()

            return@runBlocking shoppingItem.toCore()
        }

    override fun getItems(): List<ShoppingItem> {
        return listOf()
    }

    override fun getItemById(id: String): ShoppingItem? = null
}