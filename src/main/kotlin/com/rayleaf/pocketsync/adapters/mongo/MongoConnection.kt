package com.rayleaf.pocketsync.adapters.mongo

import com.mongodb.kotlin.client.MongoClient
import com.mongodb.kotlin.client.MongoDatabase
import com.rayleaf.pocketsync.common.errors.EnvVarError
import io.ktor.util.logging.*
import org.bson.Document
import org.koin.core.annotation.Single

private val log = KtorSimpleLogger(MongoConnection::class.java.packageName)

/**
 * The connection to the MongoDB named by the environment, shared by everything that is stored there.
 */
@Single
class MongoConnection {
    private val dbUrl = System.getenv("DB_URL") ?: throw EnvVarError("DB_URL is not set")
    private val dbUser = System.getenv("DB_USER") ?: throw EnvVarError("DB_USER is not set")
    private val dbPassword = System.getenv("DB_PASSWORD") ?: throw EnvVarError("DB_PASSWORD is not set")
    private val dbName = System.getenv("DB_NAME") ?: throw EnvVarError("DB_NAME is not set")

    val database: MongoDatabase = MongoClient.create("mongodb://$dbUser:$dbPassword@$dbUrl").getDatabase(dbName)

    init {
        database.runCommand(Document("ping", 1))
        log.info("Connected to MongoDB at $dbUrl, using database '$dbName'")
    }
}
