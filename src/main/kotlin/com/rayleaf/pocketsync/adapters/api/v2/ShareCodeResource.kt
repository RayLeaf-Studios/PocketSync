package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.adapters.api.v2.model.ShareCodeDto
import com.rayleaf.pocketsync.adapters.api.v2.model.SharedListDto
import com.rayleaf.pocketsync.ports.`in`.ShareCodeService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.util.*
import org.koin.ktor.ext.inject

/**
 * Route for share codes: short codes people can tell each other to share a shopping list. A code is only
 * used to find the list's id; everything else about a list goes by the id.
 */
fun Route.shareCode() {
    val shareCodeService by application.inject<ShareCodeService>()

    /**
     * Get the share code of a shopping list. Not a GET, because it creates the code or makes it last longer.
     */
    post("/lists/{id}/share-code") {
        val id = call.parameters.getOrFail("id")

        val shareCode = blocking { shareCodeService.getShareCode(id) }

        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respond(ShareCodeDto(shareCode.code, shareCode.expiresAt))
    }

    /**
     * Find the shopping list a share code stands for.
     */
    get("/share-codes/{code}") {
        val code = call.parameters.getOrFail("code")

        val listId = blocking { shareCodeService.findListId(code) }

        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respond(SharedListDto(listId))
    }
}
