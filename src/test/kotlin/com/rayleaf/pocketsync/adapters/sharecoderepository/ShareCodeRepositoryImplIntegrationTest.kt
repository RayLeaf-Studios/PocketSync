package com.rayleaf.pocketsync.adapters.sharecoderepository

import com.rayleaf.pocketsync.adapters.mongo.MongoConnection
import com.rayleaf.pocketsync.core.model.ShareCode
import com.rayleaf.pocketsync.support.requireDatabase
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import kotlin.random.Random
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Runs against a real MongoDB and is skipped without one, see [requireDatabase].
 */
class ShareCodeRepositoryImplIntegrationTest {
    // MongoDB deletes expired codes by its own clock, so these tests must not live in the past.
    private val now = System.currentTimeMillis()
    private val later = now + 3_600_000

    @BeforeTest
    fun setUp() = requireDatabase()

    private fun newId() = UUID.randomUUID().toString()
    private fun newCode() = Random.nextInt(100_000_000).toString().padStart(8, '0')

    @Test
    fun `a code comes back as it was stored until it expires`() {
        val stored = ShareCode("0" + newCode().drop(1), newId(), later)

        assertTrue(repository.insert(stored, now))

        assertEquals(stored, repository.find(stored.code, now))
        assertEquals(stored, repository.find(stored.code, later - 1))
        assertNull(repository.find(stored.code, later))
        assertNull(repository.find(newCode(), now))
    }

    @Test
    fun `a code is extended until it expires`() {
        val stored = ShareCode(newCode(), newId(), later)
        assertNull(repository.extend(stored.listId, later, now))
        repository.insert(stored, now)

        val extended = stored.copy(expiresAt = later + 1000)
        assertEquals(extended, repository.extend(stored.listId, later + 1000, later - 1))
        assertEquals(extended, repository.find(stored.code, later))

        assertNull(repository.extend(stored.listId, later + 5000, later + 1000))
    }

    @Test
    fun `neither a code nor a list is stored twice while the first one is valid`() {
        val first = ShareCode(newCode(), newId(), later)
        val sameList = ShareCode(newCode(), first.listId, later + 1000)
        val sameCode = ShareCode(first.code, newId(), later + 1000)
        repository.insert(first, now)

        assertFalse(repository.insert(sameList, now))
        assertFalse(repository.insert(sameCode, now))
        assertEquals(first, repository.find(first.code, now))

        assertTrue(repository.insert(sameList, later))
        assertTrue(repository.insert(sameCode, later))
        assertEquals(sameCode, repository.find(first.code, later))
    }

    @Test
    fun `of many codes inserted for a list at the same moment exactly one is stored`() {
        val listId = newId()
        val pool = Executors.newFixedThreadPool(20)
        val start = CountDownLatch(1)

        val stored = try {
            val inserts = List(20) {
                pool.submit(Callable {
                    start.await()
                    repository.insert(ShareCode(newCode(), listId, later), now)
                })
            }
            start.countDown()
            inserts.count { it.get() }
        } finally {
            pool.shutdownNow()
        }

        assertEquals(1, stored)
    }

    private companion object {
        val repository by lazy { ShareCodeRepositoryImpl(MongoConnection()) }
    }
}
