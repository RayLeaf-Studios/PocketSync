package com.rayleaf.pocketsync.api.v1

import com.rayleaf.pocketsync.core.SyncService
import io.ktor.http.HttpStatusCode
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.util.reflect.TypeInfo
import org.koin.ktor.ext.inject


fun Route.shoppingList() {
    val syncService by inject<SyncService>()

    route("/shopping") {
        get {
            call.respond(syncService.getShoppingItems(), TypeInfo(List::class))
        }

        post {
            call.respond(HttpStatusCode.Created, TypeInfo(Unit::class))
        }
    }
}