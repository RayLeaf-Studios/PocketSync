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

        post {
            val body = call.receive<NewShoppingListDto>()
            val newList = syncService.createShoppingList(body.name)

            call.respond<ShoppingListDto>(HttpStatusCode.Created, newList.toDto())
        }

        delete("/{id}") {
            call.respond(HttpStatusCode.NotImplemented)
        }

        route("/{id}/items") {
            post {
                val listId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest)
                val body = call.receive<NewShoppingItemDto>()

                call.respond(HttpStatusCode.Created, syncService.addShoppingItemToList(listId, body.toCore(listId)))
            }

            patch("/{itemId}") {
                val body = call.receive<ShoppingItemDto>()

                call.respond(HttpStatusCode.Created, syncService.updateItem(body.toCore()))
            }
        }
    }
}