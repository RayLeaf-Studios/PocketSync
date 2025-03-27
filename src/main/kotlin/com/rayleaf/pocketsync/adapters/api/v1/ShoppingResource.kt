package com.rayleaf.pocketsync.adapters.api.v1

import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v1.model.toCore
import com.rayleaf.pocketsync.adapters.api.v1.model.toDto
import com.rayleaf.pocketsync.core.model.NewShoppingItem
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
            val id = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest)
            call.respond(HttpStatusCode.OK, syncService.getShoppingItemById(id))
        }

        post("/{id}/items") {
            val body = call.receive<NewShoppingItem>()
            call.respond(HttpStatusCode.Created, syncService.addShoppingItem(body))
        }

        post {
            val body = call.receive<NewShoppingListDto>()
            val newList = syncService.createShoppingList(body.toCore())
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