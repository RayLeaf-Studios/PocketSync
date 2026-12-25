package com.rayleaf.pocketsync.core.model

/**
 * Tells a device that is watching a shopping list that it should sync. An event never carries the change
 * itself, so losing one, or getting one twice, cannot make a device's state wrong.
 */
sealed interface ListEvent {

    /**
     * The list changed on the server.
     *
     * @property cursor The version of the list. A device whose cursor is the same has seen the change.
     */
    data class Changed(val cursor: Long) : ListEvent

    /**
     * The list was deleted for every device.
     */
    data object Deleted : ListEvent
}
