package com.rayleaf.pocketsync.support

import com.rayleaf.pocketsync.common.exceptions.ResyncRequiredException
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.HybridLogicalClock
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingListChanges
import com.rayleaf.pocketsync.core.model.SyncResult
import com.rayleaf.pocketsync.ports.`in`.SyncService
import java.time.Clock
import java.util.UUID

/**
 * A stand-in for the app on one phone. It keeps its own copy of a list, changes it without asking the
 * server, and syncs when told to. It follows the rules a real client has to follow:
 *
 * - a write stamps only the fields whose value changed,
 * - a stamp is later than every stamp the device has made or seen,
 * - a sync sends the items changed since the last sync and merges what comes back.
 *
 * @property nodeId The node id this device puts into its stamps.
 * @param wallClock The device's own clock, which may be wrong.
 * @param service The server.
 */
class Device(val nodeId: String, private val wallClock: Clock, private val service: SyncService) {
    private lateinit var list: ShoppingList
    private var cursor: Long? = null
    private var lastWall = 0L
    private var counter = 0

    /** Ids of the items changed since the last sync. */
    private val changed = linkedSetOf<String>()

    /** Ids of the items added on this device that the server has not confirmed yet. */
    private val unconfirmed = mutableSetOf<String>()
    private var nameChanged = false
    private var categoryOrderChanged = false

    val listId: String get() = list.id
    val listName: String get() = list.name.value
    val categoryOrder: List<String>? get() = list.categoryOrder?.value
    val state: ShoppingList get() = list

    /** The items a user would see, as "name amount [x]" in the app's display order. */
    val visible: List<String>
        get() = list.items.values
            .filterNot { it.deleted.value }
            .sortedWith(compareBy({ it.checked.value }, { it.name.value }, { it.id }))
            .map { "${it.name.value} ${it.amount.value.orEmpty()} [${if (it.checked.value) "x" else " "}]" }

    fun item(id: String): ShoppingItem = list.items.getValue(id)

    fun newList(name: String): String {
        list = ShoppingList(UUID.randomUUID().toString(), stamped(name), null, emptyMap())
        return list.id
    }

    /** Uploads the list this device created, so other devices can join it. */
    fun share(): Boolean {
        val result = service.createShoppingList(list)
        confirm(result.sync)
        return result.created
    }

    /** Fetches a list another device shared. */
    fun join(listId: String) {
        val full = service.syncShoppingList(listId, null, ShoppingListChanges())
        list = ShoppingList(listId, full.name, full.categoryOrder, emptyMap())
        confirm(full)
    }

    fun add(name: String, category: String = "So", amount: String? = "1", unit: String? = "x"): String {
        val id = UUID.randomUUID().toString()
        val item = ShoppingItem(
            id = id,
            name = stamped(name),
            category = stamped(category),
            suggestedUnit = stamped(null),
            amount = stamped(amount),
            unit = stamped(unit),
            checked = stamped(false),
            deleted = stamped(false),
        )
        list = list.copy(items = list.items + (id to item))
        changed += id
        unconfirmed += id
        return id
    }

    fun setChecked(id: String, checked: Boolean) =
        write(id) { if (it.checked.value == checked) it else it.copy(checked = stamped(checked)) }

    fun setName(id: String, name: String) =
        write(id) { if (it.name.value == name) it else it.copy(name = stamped(name)) }

    fun setAmount(id: String, amount: String?) =
        write(id) { if (it.amount.value == amount) it else it.copy(amount = stamped(amount)) }

    fun setCategory(id: String, category: String) =
        write(id) { if (it.category.value == category) it else it.copy(category = stamped(category)) }

    fun delete(id: String) = write(id) { if (it.deleted.value) it else it.copy(deleted = stamped(true)) }

    fun undoDelete(id: String) = write(id) { if (it.deleted.value) it.copy(deleted = stamped(false)) else it }

    /** The bulk action "uncheck all": one write per item this device can see. */
    fun uncheckAll() = list.items.values.filterNot { it.deleted.value }.forEach { setChecked(it.id, false) }

    /** The bulk action "remove checked": one write per item this device can see. */
    fun removeChecked() =
        list.items.values.filter { it.checked.value && !it.deleted.value }.forEach { delete(it.id) }

    fun rename(name: String) {
        list = list.copy(name = stamped(name))
        nameChanged = true
    }

    fun reorderCategories(order: List<String>) {
        list = list.copy(categoryOrder = stamped(order))
        categoryOrderChanged = true
    }

    fun sync(): SyncResult {
        val changes = ShoppingListChanges(
            name = list.name.takeIf { nameChanged },
            categoryOrder = list.categoryOrder.takeIf { categoryOrderChanged },
            items = changed.map(::item),
        )

        val result = try {
            service.syncShoppingList(list.id, cursor, changes)
        } catch (_: ResyncRequiredException) {
            return resync()
        }

        confirm(result)
        return result
    }

    /**
     * The server could not serve this device's cursor. Take the server's list as the truth: drop every
     * local item the server does not have, unless it was added here and never reached the server.
     */
    private fun resync(): SyncResult {
        val full = service.syncShoppingList(list.id, null, ShoppingListChanges())
        val onServer = full.items.map { it.id }.toSet()

        list = list.copy(items = list.items.filterKeys { it in onServer || it in unconfirmed })
        changed.retainAll(list.items.keys)
        cursor = full.cursor
        observe(full)
        list = list.merge(ShoppingListChanges(full.name, full.categoryOrder, full.items))

        return sync()
    }

    private fun write(id: String, change: (ShoppingItem) -> ShoppingItem) {
        val before = item(id)
        val after = change(before)
        if (after == before) return

        list = list.copy(items = list.items + (id to after))
        changed += id
    }

    private fun confirm(result: SyncResult) {
        observe(result)
        list = list.merge(ShoppingListChanges(result.name, result.categoryOrder, result.items))
        cursor = result.cursor
        changed.clear()
        unconfirmed.clear()
        nameChanged = false
        categoryOrderChanged = false
    }

    private fun <T> stamped(value: T): CrdtField<T> = CrdtField(value, tick())

    /** A local write: use the wall clock if it moved forward, otherwise count up. */
    private fun tick(): HybridLogicalClock {
        val now = wallClock.millis()
        if (now > lastWall) {
            lastWall = now
            counter = 0
        } else {
            counter++
        }
        return HybridLogicalClock(lastWall, counter, nodeId)
    }

    /** After a sync: never stamp earlier than anything the server sent. */
    private fun observe(result: SyncResult) {
        val seen = result.items.flatMap {
            listOf(it.name, it.category, it.suggestedUnit, it.amount, it.unit, it.checked, it.deleted)
        }.map { it.hlc } + listOfNotNull(result.name.hlc, result.categoryOrder?.hlc)

        seen.forEach {
            if (it.physicalTime > lastWall || (it.physicalTime == lastWall && it.logicalCounter > counter)) {
                lastWall = it.physicalTime
                counter = it.logicalCounter
            }
        }
    }
}
