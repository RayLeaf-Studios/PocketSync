package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.adapters.listevents.InMemoryListEvents
import com.rayleaf.pocketsync.common.exceptions.ConcurrentUpdateException
import com.rayleaf.pocketsync.common.exceptions.InvalidRequestException
import com.rayleaf.pocketsync.common.exceptions.ListNotFoundException
import com.rayleaf.pocketsync.common.exceptions.ShareCodeNotFoundException
import com.rayleaf.pocketsync.common.exceptions.TooManyAttemptsException
import com.rayleaf.pocketsync.support.Device
import com.rayleaf.pocketsync.support.InMemoryShareCodeRepository
import com.rayleaf.pocketsync.support.InMemoryShoppingRepository
import com.rayleaf.pocketsync.support.MutableClock
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class ShareCodeServiceImplTest {
    private val clock = MutableClock()
    private val shoppingRepository = InMemoryShoppingRepository()
    private val shareCodeRepository = InMemoryShareCodeRepository()
    private val syncService = SyncServiceImpl(shoppingRepository, InMemoryListEvents(), SyncSettings(), clock)
    private val service = ShareCodeServiceImpl(shareCodeRepository, shoppingRepository, clock)

    private fun sharedList(): String = Device("a", clock, syncService).run {
        newList("Groceries")
        share()
        listId
    }

    /** A code that differs from the given one in every digit. */
    private fun wrong(code: String) = code.map { '0' + (it.digitToInt() + 1) % 10 }.joinToString("")

    @Test
    fun `a code has eight digits and leads to its list`() {
        val lists = List(50) { sharedList() }

        val codes = lists.map { service.getShareCode(it) }

        assertTrue(codes.all { it.code.matches(Regex("[0-9]{8}")) })
        assertEquals(50, codes.map { it.code }.toSet().size)
        assertEquals(lists, codes.map { service.findListId(it.code) })
    }

    @Test
    fun `asking again returns the same code and makes it last for the full time again`() {
        val list = sharedList()
        val first = service.getShareCode(list)
        assertEquals(clock.now + SHARE_CODE_LIFETIME.inWholeMilliseconds, first.expiresAt)

        clock.advance(SHARE_CODE_LIFETIME - 1.milliseconds)
        val second = service.getShareCode(list)
        assertEquals(first.code, second.code)

        clock.advance(SHARE_CODE_LIFETIME - 1.milliseconds)
        assertEquals(list, service.findListId(first.code))
    }

    @Test
    fun `an expired code leads nowhere and the list gets a new one`() {
        val list = sharedList()
        val old = service.getShareCode(list)

        clock.advance(SHARE_CODE_LIFETIME)

        assertFailsWith<ShareCodeNotFoundException> { service.findListId(old.code) }
        val new = service.getShareCode(list)
        assertNotEquals(old.code, new.code)
        assertEquals(list, service.findListId(new.code))
    }

    @Test
    fun `there is no code for a list the server does not have, and none that leads to a deleted one`() {
        assertFailsWith<ListNotFoundException> { service.getShareCode(UUID.randomUUID().toString()) }
        assertFailsWith<InvalidRequestException> { service.getShareCode("Groceries") }

        val list = sharedList()
        val code = service.getShareCode(list).code
        syncService.deleteShoppingList(list)
        assertFailsWith<ShareCodeNotFoundException> { service.findListId(code) }
    }

    @Test
    fun `a code that is taken is replaced by another one, but not forever`() {
        val list = sharedList()

        shareCodeRepository.refuseInserts = 3
        assertEquals(list, service.findListId(service.getShareCode(list).code))

        shareCodeRepository.refuseInserts = Int.MAX_VALUE
        assertFailsWith<ConcurrentUpdateException> { service.getShareCode(sharedList()) }
    }

    @Test
    fun `after too many wrong codes even the right one is refused until the minute is over`() {
        val list = sharedList()
        val code = service.getShareCode(list).code
        repeat(MAX_WRONG_CODES_PER_MINUTE) {
            assertFailsWith<ShareCodeNotFoundException> { service.findListId(wrong(code)) }
        }

        clock.advance(59_500.milliseconds)
        assertEquals(1, assertFailsWith<TooManyAttemptsException> { service.findListId(code) }.retryAfterSeconds)

        clock.advance(500.milliseconds)
        assertEquals(list, service.findListId(code))
    }

    @Test
    fun `right codes and malformed ones do not count as wrong`() {
        val list = sharedList()
        val code = service.getShareCode(list).code

        repeat(3 * MAX_WRONG_CODES_PER_MINUTE) {
            assertEquals(list, service.findListId(code))
            listOf("", "1234567", "123456789", "1234 5678", "1234567a", "１２３４５６７８").forEach {
                assertFailsWith<InvalidRequestException>(it) { service.findListId(it) }
            }
        }
    }

    @Test
    fun `wrong codes tried at the same moment are limited as well`() {
        val code = service.getShareCode(sharedList()).code
        val pool = Executors.newFixedThreadPool(32)
        val start = CountDownLatch(1)

        val outcomes = try {
            val attempts = List(200) {
                pool.submit(Callable {
                    start.await()
                    runCatching { service.findListId(wrong(code)) }.exceptionOrNull()
                })
            }
            start.countDown()
            attempts.map { it.get() }
        } finally {
            pool.shutdownNow()
        }

        assertEquals(MAX_WRONG_CODES_PER_MINUTE, outcomes.count { it is ShareCodeNotFoundException })
        assertEquals(200 - MAX_WRONG_CODES_PER_MINUTE, outcomes.count { it is TooManyAttemptsException })
    }

    @Test
    fun `a clock that is set back does not block codes for longer`() {
        val list = sharedList()
        val code = service.getShareCode(list).code
        repeat(MAX_WRONG_CODES_PER_MINUTE) { runCatching { service.findListId(wrong(code)) } }

        clock.advance((-60).minutes)

        assertEquals(list, service.findListId(code))
    }
}
