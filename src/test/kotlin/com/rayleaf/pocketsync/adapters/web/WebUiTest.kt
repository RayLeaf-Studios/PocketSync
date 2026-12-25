package com.rayleaf.pocketsync.adapters.web

import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.support.pocketSyncTest
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WebUiTest {

    @Test
    fun `the page and every file it refers to are served`() = pocketSyncTest {
        val page = client.get("/")
        assertEquals(HttpStatusCode.OK, page.status)
        assertTrue(page.contentType()!!.match(ContentType.Text.Html))

        val files = Regex("(?:href|src)=\"(assets/[^\"]+)\"").findAll(page.bodyAsText()).map { it.groupValues[1] }.toList()
        assertTrue(files.isNotEmpty())
        files.forEach { assertEquals(HttpStatusCode.OK, client.get("/$it").status, it) }
    }

    @Test
    fun `scripts have a type browsers accept for modules`() = pocketSyncTest {
        listOf("app.js", "model.js", "sync.js", "events.js", "categories.js").forEach {
            val script = client.get("/assets/$it")
            assertEquals(HttpStatusCode.OK, script.status, it)
            assertEquals("javascript", script.contentType()?.contentSubtype, it)
        }
    }

    @Test
    fun `the page is protected against foreign content and embedding`() = pocketSyncTest {
        listOf("/", "/assets/app.js").forEach {
            val policy = assertNotNull(client.get(it).headers["Content-Security-Policy"], it)
            assertContains(policy, "default-src 'none'")
            assertContains(policy, "frame-ancestors 'none'")
        }
    }

    @Test
    fun `the page is served without the access token, the API is not`() = pocketSyncTest(
        settings = SyncSettings(apiToken = "s3cret"),
    ) {
        assertEquals(HttpStatusCode.OK, client.get("/").status)
        assertEquals(
            HttpStatusCode.Unauthorized,
            client.delete("/api/v2/lists/6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11").status,
        )
    }

    @Test
    fun `other paths are not answered by the UI`() = pocketSyncTest {
        assertEquals(HttpStatusCode.NotFound, client.get("/nothing-here").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/assets/nothing-here.js").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/assets/../application.yaml").status)
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }
}
