package com.rayleaf.pocketsync.plugins

import com.rayleaf.pocketsync.adapters.api.v2.model.ErrorDto
import com.rayleaf.pocketsync.common.exceptions.ClockAheadException
import com.rayleaf.pocketsync.common.exceptions.CommonException
import com.rayleaf.pocketsync.common.exceptions.ConcurrentUpdateException
import com.rayleaf.pocketsync.common.exceptions.InvalidRequestException
import com.rayleaf.pocketsync.common.exceptions.ListNotFoundException
import com.rayleaf.pocketsync.common.exceptions.ResyncRequiredException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import org.koin.ktor.ext.inject
import java.time.Clock

fun Application.configureStatusPages() {
    val clock by inject<Clock>()

    suspend fun ApplicationCall.respondError(status: HttpStatusCode, error: String, message: String) =
        respond(status, ErrorDto(error, message, clock.millis()))

    install(StatusPages) {
        exception<CommonException> { call, cause ->
            val message = cause.message
            when (cause) {
                is InvalidRequestException ->
                    call.respondError(HttpStatusCode.BadRequest, "INVALID_REQUEST", message ?: "Bad Request")

                is ListNotFoundException ->
                    call.respondError(HttpStatusCode.NotFound, "LIST_NOT_FOUND", message ?: "Not Found")

                is ResyncRequiredException ->
                    call.respondError(HttpStatusCode.Conflict, "RESYNC_REQUIRED", message ?: "Resync required")

                is ClockAheadException ->
                    call.respondError(HttpStatusCode.UnprocessableEntity, "CLOCK_AHEAD", message ?: "Clock ahead")

                is ConcurrentUpdateException ->
                    call.respondError(HttpStatusCode.ServiceUnavailable, "BUSY", message ?: "Busy")

                else -> {
                    call.application.log.error("Unhandled exception: ${cause.localizedMessage}", cause)
                    call.respondError(HttpStatusCode.InternalServerError, "INTERNAL_ERROR", "Internal Server Error")
                }
            }
        }

        // The request body is missing, is not JSON, or does not have the fields the route expects.
        exception<BadRequestException> { call, cause ->
            val reason = generateSequence<Throwable>(cause) { it.cause }.last().message
            call.respondError(HttpStatusCode.BadRequest, "INVALID_REQUEST", reason ?: "Bad Request")
        }

        // The request has no JSON body, e.g. no Content-Type at all. Up to Ktor 3.5 the engine answered this
        // with 415 itself; since 3.6 the exception reaches this plugin and would end up in the catch-all below.
        exception<CannotTransformContentToTypeException> { call, _ ->
            call.respond(HttpStatusCode.UnsupportedMediaType)
        }

        exception<Throwable> { call, cause ->
            call.application.log.error("Unhandled exception: ${cause.localizedMessage}", cause)
            call.respondError(HttpStatusCode.InternalServerError, "INTERNAL_ERROR", "Internal Server Error")
        }
    }
}
