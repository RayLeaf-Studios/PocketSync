package com.rayleaf.pocketsync.adapters.listevents

import com.rayleaf.pocketsync.core.model.ListEvent.Changed
import com.rayleaf.pocketsync.core.model.ListEvent.Deleted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

class InMemoryListEventsTest {
    private val events = InMemoryListEvents()

    @Test
    fun `an event reaches every subscriber of its list and nobody else`() = runBlocking {
        val (first, second) = List(2) { events.subscribe("groceries") }
        val other = events.subscribe("hardware")

        events.publish("groceries", Changed(1))

        assertEquals(Changed(1), first.events.first())
        assertEquals(Changed(1), second.events.first())
        assertNull(withTimeoutOrNull(50.milliseconds) { other.events.first() })
    }

    @Test
    fun `a subscriber that falls behind gets the latest event, whatever order they came in`() = runBlocking {
        val subscription = events.subscribe("groceries")

        listOf(4, 6, 5).forEach { events.publish("groceries", Changed(it.toLong())) }
        assertEquals(Changed(6), subscription.events.first())

        events.publish("groceries", Deleted)
        assertEquals(Deleted, subscription.events.first())

        // The list was shared again, which starts its version anew.
        events.publish("groceries", Changed(1))
        assertEquals(Changed(1), subscription.events.first())
    }

    @Test
    fun `nothing is kept of a closed subscription`() {
        val (first, second) = List(2) { events.subscribe("groceries") }

        first.close()
        assertEquals(1, events.watchedLists)
        second.close()
        assertEquals(0, events.watchedLists)
    }
}
