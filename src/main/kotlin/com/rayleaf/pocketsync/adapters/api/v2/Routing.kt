package com.rayleaf.pocketsync.adapters.api.v2

import io.ktor.server.routing.*

/**
 * Routing configuration for API version 2.
 */
fun Route.routing() {
    route("/v2") {
        shoppingList()
        shareCode()
    }
}
