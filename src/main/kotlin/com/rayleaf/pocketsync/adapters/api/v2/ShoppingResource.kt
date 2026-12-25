package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.adapters.api.v2.mapper.SyncMapper.toCore
import com.rayleaf.pocketsync.adapters.api.v2.mapper.SyncMapper.toDto
import com.rayleaf.pocketsync.adapters.api.v2.model.ListChangedDto
import com.rayleaf.pocketsync.adapters.api.v2.model.NewShoppingListDto
import com.rayleaf.pocketsync.adapters.api.v2.model.SyncRequestDto
import com.rayleaf.pocketsync.core.model.ListEvent
import com.rayleaf.pocketsync.ports.`in`.SyncService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.server.util.*
import io.ktor.sse.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.ktor.ext.inject
import kotlin.time.Duration.Companion.seconds

/**
 * How often something is sent on a stream of events that has nothing to tell. It lets both sides notice a
 * broken connection and has to be shorter than the idle timeout of proxies, which is often 60 seconds.
 */
private val HEARTBEAT_PERIOD = 25.seconds

/**
 * Route for syncing shopping lists.
 *
 * A list is addressed by its id only. The id is a random UUID created by the device that shares the list,
 * and whoever knows it can read and change the list. [shareCode] lets people exchange it without typing it.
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
         * Watch a shopping list: a stream of server-sent events telling the device when to sync. This is
         * not `sse { }`, because that has already answered 200 when its block runs, while a list that does
         * not exist has to be answered with 404.
         */
        route("/events") {
            // Stop when the device leaves, not when a later heartbeat fails. Only here: a sync that has
            // begun is completed even if nobody waits for the answer any more.
            install(HttpRequestLifecycle) { cancelCallOnClose = true }

            get {
                val id = call.parameters.getOrFail("id")

                val events = blocking { syncService.watchShoppingList(id) }

                call.response.header(HttpHeaders.CacheControl, "no-store")
                // Tells nginx to pass events on at once instead of collecting them.
                call.response.header("X-Accel-Buffering", "no")
                call.respond(SSEServerContent(call, handle = {
                    heartbeat { period = HEARTBEAT_PERIOD }
                    events.collect { send(it.toServerSentEvent()) }
                }))
            }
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

private fun ListEvent.toServerSentEvent() = when (this) {
    is ListEvent.Changed -> ServerSentEvent(event = "changed", data = Json.encodeToString(ListChangedDto(cursor)))
    // Clients skip an event without data.
    ListEvent.Deleted -> ServerSentEvent(event = "deleted", data = "{}")
}

/**
 * Runs a call into the service off the threads that serve requests, because the service blocks on the
 * database.
 */
internal suspend fun <T> blocking(block: () -> T): T = withContext(Dispatchers.IO) { block() }
