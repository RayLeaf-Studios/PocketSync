package com.rayleaf.pocketsync.adapters.api.v1

import io.ktor.server.routing.*

fun Route.v1() {
    route("/v1") {
        route("test") {  }
        shoppingList()
        sockets()
    }
}