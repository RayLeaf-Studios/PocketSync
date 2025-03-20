package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.api.configureRouting
import com.rayleaf.pocketsync.config.configureMonitoring
import com.rayleaf.pocketsync.config.configureSecurity
import com.rayleaf.pocketsync.config.configureFrameworks
import com.rayleaf.pocketsync.config.configureOpenApi
import com.rayleaf.pocketsync.config.configureDatabases
import io.ktor.server.application.*
import io.ktor.server.netty.EngineMain

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureFrameworks()
    configureDatabases()
    configureMonitoring()
    configureOpenApi()
    configureSecurity()
    configureRouting()
}
