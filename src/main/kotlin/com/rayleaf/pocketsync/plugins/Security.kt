package com.rayleaf.pocketsync.plugins

import com.rayleaf.pocketsync.core.SyncSettings
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.get
import java.security.MessageDigest

private const val API_TOKEN_AUTH = "api-token"

/**
 * Sets up the optional server-wide access token. It decides who may talk to this server at all; which
 * list a request may touch is decided by knowing the list's id.
 */
fun Application.configureSecurity() {
    val apiToken = get<SyncSettings>().apiToken

    if (apiToken == null) {
        log.warn("API_TOKEN is not set: anyone who can reach this server can create and sync shopping lists")
        return
    }

    val expected = apiToken.toByteArray()

    authentication {
        bearer(API_TOKEN_AUTH) {
            realm = "PocketSync"
            authenticate { credential ->
                // Compares in constant time, so the response time does not reveal how much of a guess matched.
                UserIdPrincipal("api").takeIf { MessageDigest.isEqual(credential.token.toByteArray(), expected) }
            }
        }
    }
}

/**
 * Puts the routes built by [build] behind the access token, if one is configured.
 */
fun Route.withApiToken(build: Route.() -> Unit) {
    if (application.get<SyncSettings>().apiToken == null) build() else authenticate(API_TOKEN_AUTH, build = build)
}
