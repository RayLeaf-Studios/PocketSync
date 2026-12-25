package com.rayleaf.pocketsync.core.model

/**
 * What the server answers to a sync.
 *
 * @property cursor The version of the list after this sync. The device sends it as `since` next time.
 * @property serverTime The server's time in milliseconds since the epoch, so a device can correct its clock.
 * @property name The current name of the list.
 * @property categoryOrder The current category order of the list, or `null` if none was ever set.
 * @property items The items that changed since the device's cursor, deleted ones included. Items the server
 * now holds exactly as the device just sent them are left out.
 */
data class SyncResult(
    val cursor: Long,
    val serverTime: Long,
    val name: CrdtField<String>,
    val categoryOrder: CrdtField<List<String>>?,
    val items: List<ShoppingItem>,
)

/**
 * What the server answers to a request to create a list.
 *
 * @property created `true` if the list was new to the server, `false` if it existed and was merged into.
 * @property sync The state of the list after the request.
 */
data class CreateResult(val created: Boolean, val sync: SyncResult)
