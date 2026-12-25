package com.rayleaf.pocketsync

import com.rayleaf.pocketsync.support.pocketSyncTest
import io.ktor.client.request.*
import io.ktor.http.*
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {

    @Test
    fun testRoot() = pocketSyncTest {
        client.get("/health").apply {
            assertEquals(HttpStatusCode.OK, status)
        }
    }

}
