package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.adapters.listevents.InMemoryListEvents
import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.support.MutableClock
import com.rayleaf.pocketsync.support.pocketSyncServerTest
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Reads the stream of events line by line, so that these tests pin down the wire format.
 */
class ListEventsTest {
    private val clock = MutableClock()
    private val list = "/api/v2/lists/6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11"

    private fun name(name: String, counter: Int) =
        """{"name": {"value": "$name", "hlc": {"physicalTime": ${clock.now}, "logicalCounter": $counter, "nodeId": "a"}}}"""

    private suspend fun HttpClient.share(token: String? = null) = put(list) {
        token?.let { bearerAuth(it) }
        contentType(ContentType.Application.Json)
        setBody(name("Groceries", 0))
    }

    private suspend fun HttpClient.sync(json: String) = post("$list/sync") {
        contentType(ContentType.Application.Json)
        setBody(json)
    }

    /** Reads the next event as its lines, skipping heartbeats. `null` once the stream has ended. */
    private suspend fun ByteReadChannel.nextEvent(): Set<String>? {
        val lines = mutableSetOf<String>()
        while (true) {
            val line = readLine() ?: return null
            if (line.isNotEmpty() && !line.startsWith(":")) lines += line
            if (line.isEmpty() && lines.isNotEmpty()) return lines
        }
    }

    private fun changed(cursor: Int) = setOf("event: changed", """data: {"cursor":$cursor}""")

    @Test
    fun `a watching device is told the version, every change and the deletion`() = pocketSyncServerTest(clock = clock) { client ->
        client.share()

        client.prepareGet("$list/events").execute { response ->
            assertEquals(HttpStatusCode.OK, response.status)
            assertTrue(response.contentType()!!.match(ContentType.Text.EventStream))
            assertEquals("no", response.headers["X-Accel-Buffering"])
            val events = response.bodyAsChannel()
            assertEquals(changed(1), events.nextEvent())

            client.sync(name("Weekend", 1))
            assertEquals(changed(2), events.nextEvent())

            // Syncs that change nothing are not announced, so the next event is that of the third change.
            client.sync("{}")
            client.sync(name("Weekend", 1))
            client.sync(name("Party", 2))
            assertEquals(changed(3), events.nextEvent())

            client.delete(list)
            assertEquals(setOf("event: deleted", "data: {}"), events.nextEvent())
            assertNull(events.nextEvent())
        }
    }

    @Test
    fun `a list that does not exist cannot be watched`() = pocketSyncServerTest(clock = clock) { client ->
        val unknown = client.get("$list/events")
        assertEquals(HttpStatusCode.NotFound, unknown.status)
        assertTrue("LIST_NOT_FOUND" in unknown.bodyAsText())

        assertEquals(HttpStatusCode.BadRequest, client.get("/api/v2/lists/groceries/events").status)
    }

    @Test
    fun `watching a list needs the access token`() = pocketSyncServerTest(SyncSettings(apiToken = "s3cret"), clock) { client ->
        client.share(token = "s3cret")

        assertEquals(HttpStatusCode.Unauthorized, client.get("$list/events").status)
        client.prepareGet("$list/events") { bearerAuth("s3cret") }.execute {
            assertEquals(changed(1), it.bodyAsChannel().nextEvent())
        }
    }

    @Test
    fun `a device that leaves is forgotten at once`() {
        val listEvents = InMemoryListEvents()

        pocketSyncServerTest(clock = clock, listEvents = listEvents) { client ->
            client.share()
            client.prepareGet("$list/events").execute {
                assertEquals(changed(1), it.bodyAsChannel().nextEvent())
                assertEquals(1, listEvents.watchedLists)
            }

            withTimeout(5.seconds) { while (listEvents.watchedLists > 0) delay(10.milliseconds) }
        }
    }
}
