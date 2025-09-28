package com.rayleaf.pocketsync.adapters.api

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds
import com.rayleaf.pocketsync.adapters.api.v1.routing as v1

fun Application.configureRouting() {

    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
        })
    }

    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 15.seconds
        maxFrameSize = Long.MAX_VALUE
        masking = false
    }

    routing {
        get("/health") {
            call.respond(HttpStatusCode.OK)
        }

        route("/api") {
            v1()
        }
    }
}
