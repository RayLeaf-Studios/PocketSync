package com.rayleaf.pocketsync.ports.out

import com.rayleaf.pocketsync.core.model.ListEvent
import kotlinx.coroutines.flow.Flow

/**
 * Interface representing the ListEvents.
 * This carries events from the requests that change a shopping list to the devices watching it.
 */
interface ListEvents {

    /**
     * Passes an event on to everyone who is subscribed to the list. Never waits for a subscriber.
     *
     * @param listId The id of the shopping list.
     * @param event What happened to it.
     */
    fun publish(listId: String, event: ListEvent)

    /**
     * Subscribes to a list. Every event published after this call returns reaches the subscription.
     *
     * @param listId The id of the shopping list.
     * @return The subscription. It has to be closed when it is no longer needed.
     */
    fun subscribe(listId: String): Subscription

    interface Subscription : AutoCloseable {

        /**
         * The events of the list. A subscriber that falls behind only gets the latest one, which is all it
         * needs: one sync catches up with every change before it.
         */
        val events: Flow<ListEvent>
    }
}
