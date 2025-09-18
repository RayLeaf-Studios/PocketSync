package com.rayleaf.pocketsync.adapters.api.v1

import com.rayleaf.pocketsync.adapters.api.v1.mapper.NewShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.NewShoppingListMapper.toListDto
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingItemMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingListMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v1.mapper.ShoppingListMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingItemDto
import com.rayleaf.pocketsync.adapters.api.v1.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingItemDto
import com.rayleaf.pocketsync.adapters.api.v1.model.ShoppingListDto
import com.rayleaf.pocketsync.ports.`in`.SyncService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

/**
 * Route for managing shopping lists.
 */
fun Route.shoppingList() {
    val syncService by application.inject<SyncService>()

    route("/shopping-lists") {

        /**
         * Get a shopping list by name.
         */
        get("/{name}") {
            val name = call.parameters["name"] ?: return@get call.respond(
                HttpStatusCode.BadRequest,
                "Shopping list name is required"
            )

            call.respond<Collection<ShoppingListDto>>(syncService.getShoppingLists(name).toDto())
        }

        /**
         * Check if a shopping list exists by ID.
         */
        head("/{idOrName}") {
            val idOrName = call.parameters["idOrName"] ?: return@head call.respond(
                HttpStatusCode.BadRequest
            )

            call.respond(
                when (syncService.doesShoppingListExist(idOrName)) {
                    true -> HttpStatusCode.OK
                    else -> HttpStatusCode.NotFound
                }
            )
        }

        /**
         * Add a new shopping list.
         */
        post {
            val shoppingListDto = call.receive<NewShoppingListDto>().toListDto()

            val shoppingList = syncService.addShoppingList(shoppingListDto.toCore())
            call.respond(HttpStatusCode.Created, shoppingList.toDto())
        }

        /**
         * Add a new shopping item to a list.
         */
        post("/{id}/{category}/items") {
            val id = call.parameters["id"] ?: return@post call.respond(
                HttpStatusCode.BadRequest,
                "Shopping list ID is required"
            )
            val category = call.parameters["category"] ?: return@post call.respond(
                HttpStatusCode.BadRequest,
                "Shopping category is required"
            )
            val newShoppingItemDto = call.receive<NewShoppingItemDto>()

            val shoppingItem = syncService.addShoppingItem(id, newShoppingItemDto.toCore(), category)
            call.respond(HttpStatusCode.Created, shoppingItem.toDto())
        }

        /**
         * Delete a shopping list by ID.
         */
        delete("/{id}") {
            val id = call.parameters["id"] ?: return@delete call.respond(
                HttpStatusCode.BadRequest,
                "Shopping list ID is required"
            )

            syncService.deleteShoppingList(id)
            call.respond(HttpStatusCode.NoContent)
        }


        /**
         * A soon-to-be legacy way to delete a shopping item from a list.
         * Does not support or regard the given hlc timestamp in any way.
         * Hlc support will be added in the second version of the API.
         */
        delete("/{id}/{category}/items") {
            val id = call.parameters["id"] ?: return@delete call.respond(
                HttpStatusCode.BadRequest,
                "Shopping list ID is required"
            )
            val category = call.parameters["category"] ?: return@delete call.respond(
                HttpStatusCode.BadRequest,
                "Shopping category is required"
            )

            val item = call.receive<ShoppingItemDto>()

            syncService.deleteShoppingItemLegacy(id, category, item.toCore())
            call.respond(HttpStatusCode.NoContent)
        }
    }
}
