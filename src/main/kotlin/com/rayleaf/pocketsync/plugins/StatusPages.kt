package com.rayleaf.pocketsync.plugins

import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import com.rayleaf.pocketsync.common.exceptions.CommonException
import com.rayleaf.pocketsync.common.exceptions.CommonNotFoundException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<CommonException> { call, cause ->
            when (cause) {
                is CommonBadRequestException ->
                    call.respondText(text = cause.message ?: "Bad Request", status = HttpStatusCode.BadRequest)

                is CommonNotFoundException ->
                    call.respondText(text = cause.message ?: "Not Found", status = HttpStatusCode.NotFound)

                else -> {
                    call.application.log.error("Unhandled exception: ${cause.localizedMessage}", cause)
                    call.respondText(status = HttpStatusCode.InternalServerError, text = "Internal Server Error")
                }
            }
        }
    }
}
