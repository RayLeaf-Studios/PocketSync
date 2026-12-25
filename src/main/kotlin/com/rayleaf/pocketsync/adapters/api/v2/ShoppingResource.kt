package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.adapters.api.v2.mapper.SyncMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v2.mapper.SyncMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v2.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v2.model.SyncRequestDto
import com.rayleaf.pocketsync.ports.`in`.SyncService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.ktor.ext.inject

/**
 * Route for syncing shopping lists.
 *
 * A list is addressed by its id only. The id is a random UUID created by the device that shares the list,
 * and whoever knows it can read and change the list.
 */
fun Route.shoppingList() {
    val syncService by application.inject<SyncService>()

    route("/lists/{id}") {

        /**
         * Share a shopping list. Answers 201 if the list is new to the server. If it already exists, the
         * request is merged into it and answered with 200, so it is safe to repeat.
         */
        put {
            val id = call.parameters.getOrFail("id")
            val newShoppingListDto = call.receive<NewShoppingListDto>()

            val result = blocking { syncService.createShoppingList(newShoppingListDto.toCore(id)) }

            call.respond(if (result.created) HttpStatusCode.Created else HttpStatusCode.OK, result.sync.toDto())
        }

        /**
         * Sync a shopping list: merge what the device changed and return what it has not seen yet.
         * A device that only wants to fetch sends an empty JSON object.
         */
        post("/sync") {
            val id = call.parameters.getOrFail("id")
            val syncRequestDto = call.receive<SyncRequestDto>()

            val result = blocking { syncService.syncShoppingList(id, syncRequestDto.since, syncRequestDto.toCore()) }

            call.respond(result.toDto())
        }

        /**
         * Delete a shopping list for every device.
         */
        delete {
            val id = call.parameters.getOrFail("id")

            blocking { syncService.deleteShoppingList(id) }

            call.respond(HttpStatusCode.NoContent)
        }
    }
}

/**
 * Runs a call into the service off the threads that serve requests, because the service blocks on the
 * database.
 */
private suspend fun <T> blocking(block: () -> T): T = withContext(Dispatchers.IO) { block() }
