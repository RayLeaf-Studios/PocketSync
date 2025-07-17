package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.adapters.api.configureRouting
import com.rayleaf.pocketsync.plugins.configureFrameworks
import com.rayleaf.pocketsync.plugins.configureMonitoring
import com.rayleaf.pocketsync.plugins.configureOpenApi
import com.rayleaf.pocketsync.plugins.configureSecurity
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
