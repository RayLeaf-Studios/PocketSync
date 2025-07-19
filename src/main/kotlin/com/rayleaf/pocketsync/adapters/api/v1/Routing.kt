package com.rayleaf.pocketsync.adapters.api.v1

import io.ktor.server.plugins.requestvalidation.*
import io.ktor.server.routing.*

/**
 * Routing configuration for API version 1.
 */
fun Route.routing() {
    install(RequestValidation) {
//        validate<String> { bodyText ->
//            if (!bodyText.startsWith("Hello"))
//                ValidationResult.Invalid("Body text should start with 'Hello'")
//            else ValidationResult.Valid
//        }
    }

    route("/v1") {
        shoppingList()
    }
}
