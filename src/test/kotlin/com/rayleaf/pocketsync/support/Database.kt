package com.rayleaf.pocketsync.support

import org.junit.Assume.assumeTrue

/**
 * Skips a test that needs a real MongoDB unless `DB_URL`, `DB_USER`, `DB_PASSWORD` and `DB_NAME` are set, the
 * same variables the server reads. For example:
 *
 * ```
 * podman run -d --rm --name pocketsync-mongo -p 127.0.0.1:27017:27017 \
 *     -e MONGO_INITDB_ROOT_USERNAME=pocket -e MONGO_INITDB_ROOT_PASSWORD=pocket docker.io/library/mongo:7
 * DB_URL=localhost:27017 DB_USER=pocket DB_PASSWORD=pocket DB_NAME=pocketsync_test ./gradlew test
 * ```
 */
fun requireDatabase() = assumeTrue(
    "DB_URL, DB_USER, DB_PASSWORD and DB_NAME are not all set",
    listOf("DB_URL", "DB_USER", "DB_PASSWORD", "DB_NAME").all { System.getenv(it) != null },
)
