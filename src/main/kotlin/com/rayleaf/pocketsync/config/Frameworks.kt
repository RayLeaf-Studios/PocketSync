package com.rayleaf.pocketsync.config

import com.rayleaf.pocketsync.core.SyncService
import com.rayleaf.pocketsync.core.SyncServiceImpl
import com.rayleaf.pocketsync.data.shoppingrepository.ShoppingRepository
import com.rayleaf.pocketsync.data.shoppingrepository.ShoppingRepositoryImpl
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
            singleOf(::ShoppingRepositoryImpl) { bind<ShoppingRepository>() }
            singleOf(::SyncServiceImpl) { bind<SyncService>() }
        })
    }
}
