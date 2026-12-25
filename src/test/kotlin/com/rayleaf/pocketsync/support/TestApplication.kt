package com.rayleaf.pocketsync.support

import com.rayleaf.pocketsync.adapters.listevents.InMemoryListEvents
import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.pocketSync
import com.rayleaf.pocketsync.ports.out.ListEvents
import com.rayleaf.pocketsync.ports.out.ShareCodeRepository
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.client.*
import io.ktor.client.engine.java.*
import io.ktor.client.plugins.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.testing.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.dsl.module
import java.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * Runs the whole application with the storage kept in memory, so no database is needed.
 */
fun pocketSyncTest(
    settings: SyncSettings = SyncSettings(),
    clock: Clock = MutableClock(),
    test: suspend ApplicationTestBuilder.() -> Unit,
) = testApplication {
    application {
        pocketSync(inMemory(settings, clock))
    }

    test()
}

/**
 * Like [pocketSyncTest], but over a real connection. Needed for responses that do not end by themselves:
 * the test host only hands over a response once it is complete.
 */
fun pocketSyncServerTest(
    settings: SyncSettings = SyncSettings(),
    clock: Clock = MutableClock(),
    listEvents: ListEvents = InMemoryListEvents(),
    test: suspend (client: HttpClient) -> Unit,
) = runBlocking {
    val server = embeddedServer(Netty, port = 0, host = "127.0.0.1") {
        pocketSync(inMemory(settings, clock), module { single { listEvents } })
    }.start()

    try {
        val port = server.engine.resolvedConnectors().first().port
        HttpClient(Java) { defaultRequest { url("http://127.0.0.1:$port") } }.use { client ->
            withTimeout(15.seconds) { test(client) }
        }
    } finally {
        server.stop(gracePeriodMillis = 0, timeoutMillis = 500)
    }
}

private fun inMemory(settings: SyncSettings, clock: Clock) = module {
    single<ShoppingRepository> { InMemoryShoppingRepository() }
    single<ShareCodeRepository> { InMemoryShareCodeRepository() }
    single { settings }
    single { clock }
}
