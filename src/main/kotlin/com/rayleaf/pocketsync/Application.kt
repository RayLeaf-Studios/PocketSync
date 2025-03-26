package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.adapters.api.configureRouting
import com.rayleaf.pocketsync.config.configureFrameworks
import com.rayleaf.pocketsync.config.configureMonitoring
import com.rayleaf.pocketsync.config.configureOpenApi
import com.rayleaf.pocketsync.config.configureSecurity
import io.ktor.server.application.*
import io.ktor.server.netty.*

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureFrameworks()
    configureMonitoring()
    configureOpenApi()
    configureSecurity()
    configureRouting()
}
