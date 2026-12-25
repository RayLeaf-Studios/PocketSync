package com.rayleaf.pocketsync.support

import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.pocketSync
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.server.testing.*
import org.koin.dsl.module
import java.time.Clock

/**
 * Runs the whole application with the storage kept in memory, so no database is needed.
 */
fun pocketSyncTest(
    settings: SyncSettings = SyncSettings(),
    clock: Clock = MutableClock(),
    test: suspend ApplicationTestBuilder.() -> Unit,
) = testApplication {
    application {
        pocketSync(
            module {
                single<ShoppingRepository> { InMemoryShoppingRepository() }
                single { settings }
                single { clock }
            }
        )
    }

    test()
}
