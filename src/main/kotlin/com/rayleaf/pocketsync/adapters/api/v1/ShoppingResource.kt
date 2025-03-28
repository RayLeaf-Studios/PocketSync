package com.rayleaf.pocketsync.adapters.api.v1

import com.rayleaf.pocketsync.adapters.api.v1.model.*
import com.rayleaf.pocketsync.ports.`in`.SyncService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

internal fun Route.shoppingList() {
    val syncService by application.inject<SyncService>()

    route("/shopping-lists") {
        get {
            call.respond(HttpStatusCode.NotImplemented)
        }

        get("/{id}") {
            val listId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest)
            call.respond(HttpStatusCode.OK, syncService.getShoppingItems(listId))
        }

        post("/{id}/items") {
            val body = call.receive<NewShoppingItemDto>()
            val listId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest)
            call.respond(HttpStatusCode.Created, syncService.addShoppingItemToList(listId, body.toCore(listId)))
        }

        post {
            val body = call.receive<NewShoppingListDto>()
            val newList = syncService.createShoppingList(body.name)
            call.respond<ShoppingListDto>(HttpStatusCode.Created, newList.toDto())
        }

        patch("/{id}") {
            call.respond(HttpStatusCode.NotImplemented)
        }

        delete("/{id}") {
            call.respond(HttpStatusCode.NotImplemented)
        }
    }
}