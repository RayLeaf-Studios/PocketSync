package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.adapters.api.configureRouting
import com.rayleaf.pocketsync.plugins.*
import io.ktor.server.application.*
import io.ktor.server.netty.*
import org.koin.core.module.Module

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() = pocketSync()

/**
 * @param overrides Koin modules whose definitions replace the regular ones. Tests use this to swap the
 * storage, the settings and the clock.
 */
fun Application.pocketSync(vararg overrides: Module) {
    configureFrameworks(*overrides)
    configureMonitoring()
    configureOpenApi()
    configureSecurity()
    configureRouting()
    configureStatusPages()
}
