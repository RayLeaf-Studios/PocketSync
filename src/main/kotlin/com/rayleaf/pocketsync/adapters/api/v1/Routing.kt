package com.rayleaf.pocketsync.adapters.api.v1

import io.ktor.server.plugins.requestvalidation.*
import io.ktor.server.routing.*

/**
 * Routing configuration for API version 1.
 */
fun Route.routing() {
    install(RequestValidation) { }

    route("/v1") {
        shoppingList()
    }
}
