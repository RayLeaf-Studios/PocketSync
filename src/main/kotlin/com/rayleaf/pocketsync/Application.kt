package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.api.configureOpenApi
import com.rayleaf.pocketsync.config.configureMonitoring
import com.rayleaf.pocketsync.config.configureRouting
import com.rayleaf.pocketsync.config.configureSecurity
import com.rayleaf.pocketsync.api.v1.configureSockets
import com.rayleaf.pocketsync.config.configureFrameworks
import com.rayleaf.pocketsync.data.configureDatabases
import io.ktor.server.application.*
import io.ktor.server.netty.EngineMain

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureSockets()
    configureFrameworks()
    configureDatabases()
    configureMonitoring()
    configureOpenApi()
    configureSecurity()
    configureRouting()
}
