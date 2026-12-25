package com.rayleaf.pocketsync.adapters.api

import com.rayleaf.pocketsync.plugins.withApiToken
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds
import com.rayleaf.pocketsync.adapters.api.v2.routing as v2

fun Application.configureRouting() {

    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            // A field this server does not know is skipped, so a newer app can talk to an older server.
            ignoreUnknownKeys = true
            // A request may leave out a value that is null, which is what many JSON libraries do by default.
            explicitNulls = false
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
            withApiToken {
                v2()
            }
        }
    }
}
