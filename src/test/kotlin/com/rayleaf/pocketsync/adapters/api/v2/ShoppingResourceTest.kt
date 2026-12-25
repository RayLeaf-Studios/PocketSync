package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.support.MutableClock
import com.rayleaf.pocketsync.support.pocketSyncTest
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/**
 * Talks to the application the way a device does: over HTTP, with JSON written out by hand, so that these
 * tests pin down the wire format.
 */
class ShoppingResourceTest {
    private val clock = MutableClock()
    private val now get() = clock.now

    private val list = "/api/v2/lists/6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11"
    private val milk = "0d0d6c1e-7a57-4f6e-9b1a-3c2f5e8a9b01"
    private val bread = "0d0d6c1e-7a57-4f6e-9b1a-3c2f5e8a9b02"

    private fun stamp(time: Long, node: String = "a") =
        """{"physicalTime": $time, "logicalCounter": 0, "nodeId": "$node"}"""

    private fun item(id: String, name: String, time: Long, node: String = "a", checked: Boolean = false) = """
        {
          "id": "$id",
          "name": {"value": "$name", "hlc": ${stamp(time, node)}},
          "category": {"value": "Km", "hlc": ${stamp(time, node)}},
          "suggestedUnit": {"value": null, "hlc": ${stamp(time, node)}},
          "amount": {"value": "1", "hlc": ${stamp(time, node)}},
          "unit": {"value": "x", "hlc": ${stamp(time, node)}},
          "checked": {"value": $checked, "hlc": ${stamp(time, node)}},
          "deleted": {"value": false, "hlc": ${stamp(time, node)}}
        }
    """

    private fun newList(vararg items: String) =
        """{"name": {"value": "Groceries", "hlc": ${stamp(now)}}, "items": [${items.joinToString()}]}"""

    private suspend fun HttpClient.send(method: HttpMethod, path: String, json: String? = null, token: String? = null) =
        request(path) {
            this.method = method
            token?.let { bearerAuth(it) }
            json?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
            }
        }

    private suspend fun HttpResponse.json(): JsonObject = Json.parseToJsonElement(bodyAsText()).jsonObject

    private fun JsonObject.itemIds() = getValue("items").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }

    private suspend fun HttpResponse.assertError(status: HttpStatusCode, error: String, sent: String = "") {
        assertEquals(status, this.status, "for ${request.method.value} ${request.url.encodedPath} $sent")
        val body = json()
        assertEquals(error, body.getValue("error").jsonPrimitive.content)
        assertEquals(now, body.getValue("serverTime").jsonPrimitive.long)
        assertTrue(body.getValue("message").jsonPrimitive.content.isNotBlank())
    }

    @Test
    fun `a list is shared by one device, joined by another and synced between them`() = pocketSyncTest(clock = clock) {
        // Device A shares the list. It gets nothing back, because the server holds exactly what it sent.
        val shared = client.send(HttpMethod.Put, list, newList(item(milk, "Milk", now)))
        assertEquals(HttpStatusCode.Created, shared.status)
        shared.json().let {
            assertEquals(1, it.getValue("cursor").jsonPrimitive.long)
            assertEquals(now, it.getValue("serverTime").jsonPrimitive.long)
            assertEquals("Groceries", it.getValue("name").jsonObject.getValue("value").jsonPrimitive.content)
            assertEquals(emptyList(), it.itemIds())
        }

        // Sharing again, as after a lost response, is answered with 200 and changes nothing.
        val sharedAgain = client.send(HttpMethod.Put, list, newList(item(milk, "Milk", now)))
        assertEquals(HttpStatusCode.OK, sharedAgain.status)
        assertEquals(1, sharedAgain.json().getValue("cursor").jsonPrimitive.long)

        // Device B joins by fetching the whole list.
        val joined = client.send(HttpMethod.Post, "$list/sync", "{}")
        assertEquals(HttpStatusCode.OK, joined.status)
        assertEquals(listOf(milk), joined.json().itemIds())

        // Device B adds Bread and checks Milk.
        val pushed = client.send(
            HttpMethod.Post, "$list/sync",
            """{"since": 1, "items": [${item(bread, "Bread", now + 1, "b")}, ${item(milk, "Milk", now + 1, "b", checked = true)}]}"""
        )
        assertEquals(HttpStatusCode.OK, pushed.status)
        pushed.json().let {
            assertEquals(2, it.getValue("cursor").jsonPrimitive.long)
            assertEquals(emptyList(), it.itemIds())
        }

        // Device A fetches what it has not seen.
        val pulled = client.send(HttpMethod.Post, "$list/sync", """{"since": 1}""").json()
        assertEquals(2, pulled.getValue("cursor").jsonPrimitive.long)
        assertEquals(setOf(milk, bread), pulled.itemIds().toSet())
        val pulledMilk = pulled.getValue("items").jsonArray.map { it.jsonObject }.single { it.getValue("id").jsonPrimitive.content == milk }
        assertTrue(pulledMilk.getValue("checked").jsonObject.getValue("value").jsonPrimitive.boolean)
        assertEquals("b", pulledMilk.getValue("checked").jsonObject.getValue("hlc").jsonObject.getValue("nodeId").jsonPrimitive.content)

        // Nothing changed since: an empty answer and the same cursor.
        val idle = client.send(HttpMethod.Post, "$list/sync", """{"since": 2}""").json()
        assertEquals(2, idle.getValue("cursor").jsonPrimitive.long)
        assertEquals(emptyList(), idle.itemIds())
    }

    @Test
    fun `a request may leave out a null value and may carry fields the server does not know`() = pocketSyncTest(clock = clock) {
        val sparse = """
            {
              "name": {"value": "Groceries", "hlc": ${stamp(now)}},
              "somethingNewer": {"x": 1},
              "items": [{
                "id": "$milk",
                "name": {"value": "Milk", "hlc": ${stamp(now)}},
                "category": {"value": "Km", "hlc": ${stamp(now)}},
                "suggestedUnit": {"hlc": ${stamp(now)}},
                "amount": {"hlc": ${stamp(now)}},
                "unit": {"hlc": ${stamp(now)}},
                "checked": {"value": false, "hlc": ${stamp(now)}, "somethingNewer": true},
                "deleted": {"value": false, "hlc": ${stamp(now)}}
              }]
            }
        """
        assertEquals(HttpStatusCode.Created, client.send(HttpMethod.Put, list, sparse).status)

        val fetched = client.send(HttpMethod.Post, "$list/sync", "{}").json()
        val item = fetched.getValue("items").jsonArray.single().jsonObject

        // The server itself always writes the value of a field, and leaves out a category order nobody set.
        assertEquals(JsonNull, item.getValue("amount").jsonObject.getValue("value"))
        assertEquals(JsonNull, item.getValue("suggestedUnit").jsonObject.getValue("value"))
        assertTrue("hlc" in item.getValue("amount").jsonObject)
        assertFalse("somethingNewer" in item.getValue("checked").jsonObject)
        assertFalse("categoryOrder" in fetched)
    }

    @Test
    fun `a list is deleted for everyone`() = pocketSyncTest(clock = clock) {
        client.send(HttpMethod.Put, list, newList(item(milk, "Milk", now)))

        assertEquals(HttpStatusCode.NoContent, client.send(HttpMethod.Delete, list).status)

        client.send(HttpMethod.Delete, list).assertError(HttpStatusCode.NotFound, "LIST_NOT_FOUND")
        client.send(HttpMethod.Post, "$list/sync", """{"since": 1, "items": [${item(bread, "Bread", now)}]}""")
            .assertError(HttpStatusCode.NotFound, "LIST_NOT_FOUND")
    }

    @Test
    fun `failures are answered with a status, a code and the server's time`() = pocketSyncTest(
        settings = SyncSettings(maxClockDrift = 5.minutes, tombstoneRetention = 90.days),
        clock = clock,
    ) {
        val tooLate = now + 5.minutes.inWholeMilliseconds + 1

        client.send(HttpMethod.Post, "$list/sync", "{}").assertError(HttpStatusCode.NotFound, "LIST_NOT_FOUND")
        client.send(HttpMethod.Put, list, newList(item(milk, "Milk", tooLate)))
            .assertError(HttpStatusCode.UnprocessableEntity, "CLOCK_AHEAD")
        client.send(HttpMethod.Post, "$list/sync", "{}").assertError(HttpStatusCode.NotFound, "LIST_NOT_FOUND")

        client.send(HttpMethod.Put, list, newList(item(milk, "Milk", now)))

        client.send(HttpMethod.Post, "$list/sync", """{"since": 99}""")
            .assertError(HttpStatusCode.Conflict, "RESYNC_REQUIRED")
        client.send(HttpMethod.Post, "$list/sync", """{"since": 1, "items": [${item(bread, "Bread", tooLate)}]}""")
            .assertError(HttpStatusCode.UnprocessableEntity, "CLOCK_AHEAD")

        listOf(
            HttpMethod.Post to "/api/v2/lists/groceries/sync" to "{}",
            HttpMethod.Put to "/api/v2/lists/GROCERIES" to newList(),
            HttpMethod.Post to "$list/sync" to "not json",
            HttpMethod.Post to "$list/sync" to """{"since": "soon"}""",
            HttpMethod.Post to "$list/sync" to """{"items": [{"id": "$bread"}]}""",
            HttpMethod.Post to "$list/sync" to """{"items": [${item("bread", "Bread", now)}]}""",
            HttpMethod.Put to list to """{"items": []}""",
        ).forEach { (target, body) ->
            val (method, path) = target
            client.send(method, path, body).assertError(HttpStatusCode.BadRequest, "INVALID_REQUEST", sent = body)
        }

        // A request without a JSON body is refused before it reaches the API; a device that only wants to
        // fetch sends "{}".
        assertEquals(HttpStatusCode.UnsupportedMediaType, client.send(HttpMethod.Post, "$list/sync").status)

        // None of the refused requests left a trace.
        val fetched = client.send(HttpMethod.Post, "$list/sync", "{}").json()
        assertEquals(1, fetched.getValue("cursor").jsonPrimitive.long)
        assertEquals(listOf(milk), fetched.itemIds())
    }

    @Test
    fun `with an access token configured the API refuses requests without it`() = pocketSyncTest(
        settings = SyncSettings(apiToken = "s3cret"),
        clock = clock,
    ) {
        assertEquals(HttpStatusCode.Unauthorized, client.send(HttpMethod.Put, list, newList()).status)
        assertEquals(HttpStatusCode.Unauthorized, client.send(HttpMethod.Put, list, newList(), token = "s3cre").status)
        assertEquals(HttpStatusCode.Unauthorized, client.send(HttpMethod.Put, list, newList(), token = "s3cret2").status)
        assertEquals(HttpStatusCode.Unauthorized, client.send(HttpMethod.Post, "$list/sync", "{}").status)
        assertEquals(HttpStatusCode.Unauthorized, client.send(HttpMethod.Delete, list).status)

        assertEquals(HttpStatusCode.Created, client.send(HttpMethod.Put, list, newList(), token = "s3cret").status)
        assertEquals(HttpStatusCode.OK, client.send(HttpMethod.Post, "$list/sync", "{}", token = "s3cret").status)
        assertEquals(HttpStatusCode.NoContent, client.send(HttpMethod.Delete, list, token = "s3cret").status)

        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }

    @Test
    fun `without an access token configured the API is open`() = pocketSyncTest(clock = clock) {
        assertEquals(HttpStatusCode.Created, client.send(HttpMethod.Put, list, newList()).status)
    }

    @Test
    fun `the endpoints of API v1 are gone`() = pocketSyncTest(clock = clock) {
        assertEquals(HttpStatusCode.NotFound, client.get("/api/v1/shopping-lists?name=Groceries").status)
        assertEquals(HttpStatusCode.NotFound, client.send(HttpMethod.Post, "/api/v1/shopping-lists", "{}").status)
    }
}
