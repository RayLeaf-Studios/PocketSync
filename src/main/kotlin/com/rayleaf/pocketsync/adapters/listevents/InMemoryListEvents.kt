package com.rayleaf.pocketsync.adapters.listevents

import com.rayleaf.pocketsync.core.model.ListEvent
import com.rayleaf.pocketsync.ports.out.ListEvents
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single
import java.util.concurrent.ConcurrentHashMap

/**
 * Implementation of [ListEvents] within this process.
 *
 * If several instances of the server share one database, a device is only told about changes made through
 * the instance it is connected to. It learns of the others when it syncs the next time on its own.
 */
@Single(binds = [ListEvents::class])
class InMemoryListEvents : ListEvents {
    private val subscriptions = ConcurrentHashMap<String, Set<InMemorySubscription>>()

    /** How many lists somebody is subscribed to. */
    val watchedLists: Int get() = subscriptions.size

    override fun publish(listId: String, event: ListEvent) {
        subscriptions[listId]?.forEach { it.offer(event) }
    }

    override fun subscribe(listId: String): ListEvents.Subscription {
        val subscription = InMemorySubscription(listId)
        subscriptions.merge(listId, setOf(subscription)) { present, added -> present + added }
        return subscription
    }

    private inner class InMemorySubscription(private val listId: String) : ListEvents.Subscription {
        private val latest = MutableStateFlow<ListEvent?>(null)

        override val events: Flow<ListEvent> = latest.filterNotNull()

        fun offer(event: ListEvent) = latest.update { waiting ->
            // Two requests may publish in another order than they wrote. The older version must not hide
            // the newer one.
            if (waiting is ListEvent.Changed && event is ListEvent.Changed && waiting.cursor > event.cursor) waiting
            else event
        }

        override fun close() {
            subscriptions.computeIfPresent(listId) { _, present -> (present - this).ifEmpty { null } }
        }
    }
}
