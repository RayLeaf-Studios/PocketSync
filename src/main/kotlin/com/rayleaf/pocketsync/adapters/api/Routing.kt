package com.rayleaf.pocketsync.adapters.api

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json
import com.rayleaf.pocketsync.adapters.api.v1.routing as v1

fun Application.configureRouting() {

    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
        })
    }

    routing {
        route("/api") {
            v1()
        }
    }
}
