package com.rayleaf.pocketsync.api.v1

import io.ktor.server.routing.Route
import io.ktor.server.routing.route

fun Route.v1() {
    route("/v1") {
        shoppingList()
        sockets()
    }
}