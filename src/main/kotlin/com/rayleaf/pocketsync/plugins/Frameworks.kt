package com.rayleaf.pocketsync.plugins

import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.ports.out.ShareCodeRepository
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.server.application.*
import org.koin.core.annotation.ComponentScan
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.ktor.ext.get
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import org.koin.plugin.module.dsl.module
import java.time.Clock
import org.koin.core.annotation.Module as KoinModule

/**
 * Collects every class annotated with `@Single`, `@Factory` etc. in the application. The Koin compiler plugin
 * fills it in at compile time; it replaces the `defaultModule` that the KSP processor used to generate.
 */
@KoinModule
@ComponentScan("com.rayleaf.pocketsync")
class PocketSyncModule

/**
 * What the annotated classes need but cannot declare themselves.
 */
private val environmentModule = module {
    single { SyncSettings.fromEnvironment() }
    single<Clock> { Clock.systemUTC() }
}

/**
 * @param overrides Modules whose definitions replace the regular ones. Tests use this to swap the storage.
 */
fun Application.configureFrameworks(vararg overrides: Module) {
    install(Koin) {
        slf4jLogger()
        module<PocketSyncModule>()
        modules(environmentModule, *overrides)
    }

    // Set up the storage now, so that a missing or wrong database setting stops the server at startup.
    get<ShoppingRepository>()
    get<ShareCodeRepository>()
}
