package com.rayleaf.pocketsync.adapters.web

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * The page only talks to the server it came from. The share code of a list is a secret, so nothing else
 * may run in the page, embed it or learn its address.
 */
private const val CONTENT_SECURITY_POLICY =
    "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; " +
        "base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

/**
 * Serves the web UI: a page at `/` and its files below `/assets`.
 *
 * The UI is a sync client like the app and uses nothing but the public API, so these routes need no access
 * token. The files are mounted below their own path instead of at the root, so that unknown paths are still
 * answered as they were without the UI.
 */
fun Route.webUi() {
    get("/") {
        call.protectWebUi()
        call.respondResource("index.html", "web")
    }

    staticResources("/assets", "web/assets", index = null) {
        modify { _, call -> call.protectWebUi() }
    }
}

private fun ApplicationCall.protectWebUi() {
    response.header("Content-Security-Policy", CONTENT_SECURITY_POLICY)
    response.header("Referrer-Policy", "no-referrer")
    response.header("X-Content-Type-Options", "nosniff")
    // The files carry no version in their name, so a browser must not keep using old ones after an update.
    response.header(HttpHeaders.CacheControl, "no-cache")
}
