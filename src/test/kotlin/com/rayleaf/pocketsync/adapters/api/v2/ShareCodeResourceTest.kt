package com.rayleaf.pocketsync.adapters.api.v2

import com.rayleaf.pocketsync.core.MAX_WRONG_CODES_PER_MINUTE
import com.rayleaf.pocketsync.core.SHARE_CODE_LIFETIME
import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.support.MutableClock
import com.rayleaf.pocketsync.support.pocketSyncTest
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Talks to the application over HTTP, so that these tests pin down the wire format.
 */
class ShareCodeResourceTest {
    private val clock = MutableClock()
    private val listId = "6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11"
    private val list = "/api/v2/lists/$listId"

    private suspend fun HttpClient.share() = put(list) {
        contentType(ContentType.Application.Json)
        setBody("""{"name": {"value": "Groceries", "hlc": {"physicalTime": ${clock.now}, "logicalCounter": 0, "nodeId": "a"}}}""")
    }

    private suspend fun HttpResponse.fields() =
        Json.parseToJsonElement(bodyAsText()).jsonObject.mapValues { it.value.jsonPrimitive.content }

    private suspend fun HttpResponse.assertError(status: HttpStatusCode, error: String) {
        assertEquals(status, this.status)
        assertEquals(error, fields()["error"])
    }

    @Test
    fun `a device gets a code and another one finds the list with it`() = pocketSyncTest(clock = clock) {
        client.share()

        val created = client.post("$list/share-code")
        assertEquals(HttpStatusCode.OK, created.status)
        assertEquals("no-store", created.headers[HttpHeaders.CacheControl])
        val code = created.fields().getValue("code")
        val expiresAt = (clock.now + SHARE_CODE_LIFETIME.inWholeMilliseconds).toString()
        assertEquals(mapOf("code" to code, "expiresAt" to expiresAt), created.fields())

        val found = client.get("/api/v2/share-codes/$code")
        assertEquals(HttpStatusCode.OK, found.status)
        assertEquals("no-store", found.headers[HttpHeaders.CacheControl])
        assertEquals(mapOf("listId" to listId), found.fields())
    }

    @Test
    fun `requests that fail say why`() = pocketSyncTest(clock = clock) {
        client.post("$list/share-code").assertError(HttpStatusCode.NotFound, "LIST_NOT_FOUND")
        client.post("/api/v2/lists/Groceries/share-code").assertError(HttpStatusCode.BadRequest, "INVALID_REQUEST")
        client.get("/api/v2/share-codes/1234").assertError(HttpStatusCode.BadRequest, "INVALID_REQUEST")

        repeat(MAX_WRONG_CODES_PER_MINUTE) {
            client.get("/api/v2/share-codes/12345678").assertError(HttpStatusCode.NotFound, "SHARE_CODE_NOT_FOUND")
        }
        val refused = client.get("/api/v2/share-codes/12345678")
        refused.assertError(HttpStatusCode.TooManyRequests, "TOO_MANY_ATTEMPTS")
        assertEquals("60", refused.headers[HttpHeaders.RetryAfter])
    }

    @Test
    fun `codes are behind the access token`() = pocketSyncTest(SyncSettings(apiToken = "s3cret"), clock) {
        assertEquals(HttpStatusCode.Unauthorized, client.post("$list/share-code").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v2/share-codes/12345678").status)
    }
}
