package com.rayleaf.pocketsync.config

import com.rayleaf.pocketsync.adapters.shoppingrepository.ShoppingRepositoryImpl
import com.rayleaf.pocketsync.core.SyncServiceImpl
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.server.application.*
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureFrameworks() {
    install(Koin) {
        slf4jLogger()
        modules(module {
            singleOf(::SyncServiceImpl) { bind<SyncService>() }
            singleOf(::ShoppingRepositoryImpl) { bind<ShoppingRepository>() }
        })
    }
}
