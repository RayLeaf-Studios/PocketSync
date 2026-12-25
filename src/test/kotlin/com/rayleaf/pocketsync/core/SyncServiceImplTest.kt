package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.adapters.listevents.InMemoryListEvents
import com.rayleaf.pocketsync.common.exceptions.ClockAheadException
import com.rayleaf.pocketsync.common.exceptions.ConcurrentUpdateException
import com.rayleaf.pocketsync.common.exceptions.InvalidRequestException
import com.rayleaf.pocketsync.common.exceptions.ListNotFoundException
import com.rayleaf.pocketsync.common.exceptions.ResyncRequiredException
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.HybridLogicalClock
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingListChanges
import com.rayleaf.pocketsync.core.util.ValidationUtil.MAX_ITEMS_PER_LIST
import com.rayleaf.pocketsync.support.Device
import com.rayleaf.pocketsync.support.InMemoryShoppingRepository
import com.rayleaf.pocketsync.support.MutableClock
import java.time.Clock
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SyncServiceImplTest {
    private val clock = MutableClock()
    private val repository = InMemoryShoppingRepository()
    private val events = InMemoryListEvents()
    private val settings = SyncSettings(maxClockDrift = 5.minutes, tombstoneRetention = 90.days)
    private val service = SyncServiceImpl(repository, events, settings, clock)

    private fun device(nodeId: String, wallClock: Clock = clock) = Device(nodeId, wallClock, service)

    /** Device "a" shares a list holding the given items, device "b" joins it. */
    private fun twoDevicesSharing(vararg items: String): Triple<Device, Device, List<String>> {
        val a = device("a")
        a.newList("Groceries")
        val ids = items.map { a.add(it) }
        a.share()

        val b = device("b")
        b.join(a.listId)
        return Triple(a, b, ids)
    }

    private fun syncAll(vararg devices: Device) = repeat(2) { devices.forEach { it.sync() } }

    // --- The outcomes a merge has to give, one per user action ---

    @Test
    fun `deleting one of two identical items leaves the other`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Milk", "Yogurt")

        b.delete(ids[0])
        syncAll(a, b)

        assertEquals(listOf("Milk 1 [ ]", "Yogurt 1 [ ]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `checking one of two identical items leaves the other unchecked`() {
        val (a, b, ids) = twoDevicesSharing("Eggs", "Eggs")

        b.setChecked(ids[1], true)
        syncAll(a, b)

        assertEquals(listOf("Eggs 1 [ ]", "Eggs 1 [x]"), a.visible)
        assertEquals(a.visible, b.visible)
        assertFalse(a.item(ids[0]).checked.value)
    }

    @Test
    fun `edits two devices make to different fields of one item both survive`() {
        val (a, b, ids) = twoDevicesSharing("Butter")

        a.setChecked(ids[0], true)
        b.setAmount(ids[0], "2")
        syncAll(a, b)

        assertEquals(listOf("Butter 2 [x]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `when two devices change the same field the later change wins on both`() {
        val (a, b, ids) = twoDevicesSharing("Butter")

        a.setAmount(ids[0], "2")
        clock.advance(1.seconds)
        b.setAmount(ids[0], "3")
        a.sync()
        b.sync()
        a.sync()

        assertEquals(listOf("Butter 3 [ ]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `a delete wins over an edit made on another device at the same time`() {
        val (a, b, ids) = twoDevicesSharing("Butter", "Jam")

        a.setAmount(ids[0], "2")
        b.delete(ids[0])
        syncAll(a, b)

        assertEquals(listOf("Jam 1 [ ]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `undoing a delete brings the same item back`() {
        val (a, b, ids) = twoDevicesSharing("Butter")

        a.setChecked(ids[0], true)
        a.delete(ids[0])
        syncAll(a, b)
        assertEquals(emptyList(), b.visible)

        a.undoDelete(ids[0])
        syncAll(a, b)

        assertEquals(listOf("Butter 1 [x]"), b.visible)
        assertEquals(a.state, b.state)
    }

    @Test
    fun `changing the category changes a field of the same item`() {
        val (a, b, ids) = twoDevicesSharing("Butter")

        a.setCategory(ids[0], "Km")
        b.setChecked(ids[0], true)
        syncAll(a, b)

        assertEquals(listOf("Butter 1 [x]"), b.visible)
        assertEquals("Km", b.item(ids[0]).category.value)
        assertEquals(1, b.state.items.size)
    }

    @Test
    fun `items two devices add at the same time both survive, even with the same name`() {
        val (a, b, _) = twoDevicesSharing("Milk")

        a.add("Bread")
        b.add("Bread")
        b.add("Cheese")
        syncAll(a, b)

        assertEquals(listOf("Bread 1 [ ]", "Bread 1 [ ]", "Cheese 1 [ ]", "Milk 1 [ ]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `uncheck all leaves an item alone that another device added and checked meanwhile`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread")
        a.setChecked(ids[0], true)
        syncAll(a, b)

        a.uncheckAll()
        val wine = b.add("Wine")
        b.setChecked(wine, true)
        syncAll(a, b)

        assertEquals(listOf("Bread 1 [ ]", "Milk 1 [ ]", "Wine 1 [x]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `remove checked leaves an item alone that another device checked meanwhile`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread")
        a.setChecked(ids[0], true)
        syncAll(a, b)

        a.removeChecked()
        b.setChecked(ids[1], true)
        syncAll(a, b)

        assertEquals(listOf("Bread 1 [x]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `the list name and the category order are synced, the later change winning`() {
        val (a, b, _) = twoDevicesSharing("Milk")

        a.rename("Party")
        a.reorderCategories(listOf("Ob", "Km"))
        clock.advance(1.seconds)
        b.rename("Weekend")
        syncAll(a, b)

        assertEquals("Weekend", a.listName)
        assertEquals("Weekend", b.listName)
        assertEquals(listOf("Ob", "Km"), b.categoryOrder)
    }

    @Test
    fun `changes made while offline all arrive with the next sync`() {
        val (a, b, ids) = twoDevicesSharing("Milk")

        val bread = a.add("Bread")
        a.setChecked(ids[0], true)
        a.setAmount(bread, "3")
        a.delete(ids[0])
        a.undoDelete(ids[0])
        a.rename("Party")
        assertEquals(listOf("Milk 1 [ ]"), b.also { it.sync() }.visible)

        syncAll(a, b)

        assertEquals(listOf("Bread 3 [ ]", "Milk 1 [x]"), b.visible)
        assertEquals("Party", b.listName)
        assertEquals(a.state, b.state)
    }

    @Test
    fun `a device with a slow clock still overrides what it has seen`() {
        val slowClock = MutableClock(clock.now - 1.hours.inWholeMilliseconds)
        val a = device("a")
        a.newList("Groceries")
        val milk = a.add("Milk")
        a.setChecked(milk, true)
        a.share()

        val b = device("b", wallClock = slowClock)
        b.join(a.listId)
        b.setChecked(milk, false)
        syncAll(a, b)

        assertEquals(listOf("Milk 1 [ ]"), a.visible)
        assertEquals(a.state, b.state)
    }

    // --- Creating, deleting and finding lists ---

    @Test
    fun `sharing a list twice merges instead of failing or duplicating`() {
        val a = device("a")
        a.newList("Groceries")
        a.add("Milk")

        assertTrue(a.share())
        a.add("Bread")
        assertFalse(a.share())

        val b = device("b")
        b.join(a.listId)
        assertEquals(listOf("Bread 1 [ ]", "Milk 1 [ ]"), b.visible)
    }

    @Test
    fun `two lists may have the same name`() {
        val a = device("a")
        val b = device("b")
        a.newList("Groceries")
        b.newList("Groceries")

        assertTrue(a.share())
        assertTrue(b.share())
    }

    @Test
    fun `syncing a list the server does not have fails and stores nothing`() {
        val listId = UUID.randomUUID().toString()
        val changes = ShoppingListChanges(items = listOf(item("Milk")))

        assertFailsWith<ListNotFoundException> { service.syncShoppingList(listId, null, changes) }
        assertNull(repository.findList(listId))
    }

    @Test
    fun `a deleted list is not brought back by a device that still has it`() {
        val (a, b, _) = twoDevicesSharing("Milk")

        service.deleteShoppingList(a.listId)
        b.add("Bread")

        assertFailsWith<ListNotFoundException> { b.sync() }
        assertNull(repository.findList(a.listId))
        assertFailsWith<ListNotFoundException> { service.deleteShoppingList(a.listId) }
    }

    // --- What a sync returns and writes ---

    @Test
    fun `a sync returns only what changed after the cursor and not what the device just sent`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread", "Jam")

        a.setChecked(ids[0], true)
        a.sync()
        val cheese = b.add("Cheese")
        val result = b.sync()

        assertEquals(listOf(ids[0]), result.items.map { it.id })
        assertFalse(cheese in result.items.map { it.id })
        assertEquals(emptyList(), b.sync().items)
    }

    @Test
    fun `a sync returns an item the device sent if the server holds a newer field of it`() {
        val (a, b, ids) = twoDevicesSharing("Butter")

        a.setChecked(ids[0], true)
        a.sync()
        b.setAmount(ids[0], "2")
        val result = b.sync()

        assertEquals(listOf(ids[0]), result.items.map { it.id })
        assertTrue(result.items.single().checked.value)
        assertEquals("2", result.items.single().amount.value)
    }

    @Test
    fun `sending the same request twice changes nothing the second time`() {
        val (a, _, ids) = twoDevicesSharing("Milk")
        clock.advance(1.seconds)
        val changes = ShoppingListChanges(items = listOf(a.item(ids[0]).copy(checked = field(true, clock.now, "a"))))

        val first = service.syncShoppingList(a.listId, 1, changes)
        val stored = repository.findList(a.listId)
        val writes = repository.writeAttempts
        val second = service.syncShoppingList(a.listId, 1, changes)

        assertEquals(2, first.cursor)
        assertEquals(first, second)
        assertEquals(stored, repository.findList(a.listId))
        assertEquals(writes, repository.writeAttempts)
    }

    @Test
    fun `a sync that sends nothing new does not write`() {
        val (a, b, _) = twoDevicesSharing("Milk")
        val writes = repository.writeAttempts

        val cursor = a.sync().cursor
        b.sync()

        assertEquals(1, cursor)
        assertEquals(writes, repository.writeAttempts)
    }

    // --- Requests the server refuses ---

    @Test
    fun `a stamp too far ahead of the server's time is refused and nothing is stored`() {
        val (a, _, _) = twoDevicesSharing("Milk")
        val limit = clock.now + settings.maxClockDrift.inWholeMilliseconds
        val before = repository.findList(a.listId)

        assertFailsWith<ClockAheadException> {
            service.syncShoppingList(a.listId, 1, ShoppingListChanges(items = listOf(item("Wine", time = limit + 1))))
        }
        assertFailsWith<ClockAheadException> {
            service.syncShoppingList(a.listId, 1, ShoppingListChanges(name = field("Party", limit + 1, "a")))
        }
        assertEquals(before, repository.findList(a.listId))

        service.syncShoppingList(a.listId, 1, ShoppingListChanges(items = listOf(item("Wine", time = limit))))
        assertEquals(2, repository.findList(a.listId)?.list?.items?.size)
    }

    @Test
    fun `malformed ids, stamps and values are refused`() {
        val (a, _, _) = twoDevicesSharing("Milk")
        val valid = item("Wine")

        fun refused(changes: ShoppingListChanges, listId: String = a.listId, since: Long? = 1) {
            assertFailsWith<InvalidRequestException> { service.syncShoppingList(listId, since, changes) }
        }

        refused(ShoppingListChanges(), listId = "groceries")
        refused(ShoppingListChanges(), listId = a.listId.uppercase())
        refused(ShoppingListChanges(), listId = a.listId + "\n")
        refused(ShoppingListChanges(), since = -1)
        refused(ShoppingListChanges(items = listOf(valid.copy(id = "items.\$where"))))
        refused(ShoppingListChanges(items = listOf(valid.copy(name = field("x".repeat(201), clock.now, "a")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(category = field(" ", clock.now, "a")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(amount = field("1".repeat(33), clock.now, "a")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(checked = field(true, clock.now, "")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(checked = field(true, clock.now, "node id")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(checked = field(true, -1, "a")))))
        refused(ShoppingListChanges(items = listOf(valid.copy(deleted = CrdtField(false, HybridLogicalClock(1, -1, "a"))))))
        refused(ShoppingListChanges(name = field("  ", clock.now, "a")))
        refused(ShoppingListChanges(name = field("x".repeat(51), clock.now, "a")))
        refused(ShoppingListChanges(categoryOrder = field(listOf("Ob", ""), clock.now, "a")))

        assertEquals(1, repository.findList(a.listId)?.list?.items?.size)
    }

    @Test
    fun `a list cannot grow beyond the item limit`() {
        val a = device("a")
        a.newList("Groceries")
        a.share()
        val full = List(MAX_ITEMS_PER_LIST) { item("Item $it") }
        service.syncShoppingList(a.listId, 1, ShoppingListChanges(items = full))

        assertFailsWith<InvalidRequestException> {
            service.syncShoppingList(a.listId, 2, ShoppingListChanges(items = listOf(item("One too many"))))
        }
        assertEquals(MAX_ITEMS_PER_LIST, repository.findList(a.listId)?.list?.items?.size)
    }

    @Test
    fun `a cursor the server never issued is refused`() {
        val (a, _, _) = twoDevicesSharing("Milk")

        assertFailsWith<ResyncRequiredException> { service.syncShoppingList(a.listId, 99, ShoppingListChanges()) }
    }

    // --- Deleted items are forgotten after the retention period ---

    @Test
    fun `a deleted item is kept for the retention period, counted from when the server learned of it`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread")

        a.delete(ids[0])
        clock.advance(100.days)
        a.sync()
        clock.advance(89.days)
        b.sync()

        assertEquals(listOf("Bread 1 [ ]"), b.visible)
        assertNotNull(repository.findList(a.listId)?.list?.items?.get(ids[0]))
    }

    @Test
    fun `after the retention period a deleted item is dropped and devices that saw the deletion carry on`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread")
        a.delete(ids[0])
        syncAll(a, b)

        clock.advance(91.days)
        b.setChecked(ids[1], true)
        syncAll(a, b)

        val stored = assertNotNull(repository.findList(a.listId))
        assertEquals(setOf(ids[1]), stored.list.items.keys)
        assertEquals(setOf(ids[1]), stored.itemStates.keys)
        assertEquals(2, stored.purgedThrough)
        assertEquals(listOf("Bread 1 [x]"), a.visible)
        assertEquals(a.visible, b.visible)
    }

    @Test
    fun `a device that missed a dropped deletion resyncs, loses the deleted item and keeps what it added`() {
        val (a, b, ids) = twoDevicesSharing("Milk", "Bread")
        val c = device("c")
        c.join(a.listId)

        a.delete(ids[0])
        syncAll(a, b)
        clock.advance(91.days)
        syncAll(a, b)

        c.setAmount(ids[0], "5")
        c.setChecked(ids[1], true)
        c.add("Cheese")
        assertFailsWith<ResyncRequiredException> { service.syncShoppingList(a.listId, 1, ShoppingListChanges()) }
        syncAll(c, a, b)

        assertEquals(listOf("Cheese 1 [ ]", "Bread 1 [x]"), c.visible)
        assertEquals(c.visible, a.visible)
        assertEquals(c.visible, b.visible)
        assertNull(repository.findList(a.listId)?.list?.items?.get(ids[0]))
    }

    // --- Requests that hit the same list at the same time ---

    @Test
    fun `a write that collides with another request starts over and loses neither change`() {
        val (a, b, ids) = twoDevicesSharing("Milk")
        a.add("Bread")
        b.setChecked(ids[0], true)

        repository.beforeReplace = {
            repository.beforeReplace = {}
            b.sync()
        }
        a.sync()
        b.sync()

        assertEquals(listOf("Bread 1 [ ]", "Milk 1 [x]"), b.visible)
        assertEquals(a.state, b.also { a.sync() }.state)
        assertEquals(3, repository.findList(a.listId)?.version)
    }

    @Test
    fun `a write gives up when the list keeps changing and applies nothing`() {
        val (a, _, ids) = twoDevicesSharing("Milk")
        var others = 0
        repository.beforeReplace = {
            val hook = repository.beforeReplace
            repository.beforeReplace = {}
            service.syncShoppingList(a.listId, null, ShoppingListChanges(items = listOf(item("Other ${others++}"))))
            repository.beforeReplace = hook
        }

        a.setChecked(ids[0], true)

        assertFailsWith<ConcurrentUpdateException> { a.sync() }
        assertEquals(false, repository.findList(a.listId)?.list?.items?.get(ids[0])?.checked?.value)
        assertEquals(32, others)
    }

    @Test
    fun `twenty devices adding an item at the same instant all succeed`() {
        val a = device("a")
        a.newList("Groceries")
        a.share()
        val devices = List(20) { index -> device("d$index").also { it.join(a.listId) } }
        devices.forEachIndexed { index, device -> device.add("Fruit $index", category = "Ob") }

        inParallel(devices.map { device -> { device.sync() } })
        a.sync()

        assertEquals(20, a.visible.size)
        assertEquals((0 until 20).map { "Fruit $it" }.toSet(), a.state.items.values.map { it.name.value }.toSet())
        assertEquals(21, repository.findList(a.listId)?.version)
    }

    @Test
    fun `an add that races with the deletion of the last item of its category is never lost`() {
        val (a, b, ids) = twoDevicesSharing("Apple")
        var last = ids[0]

        val added = (1..150).map { round ->
            a.delete(last)
            val fresh = b.add("Apple $round", category = "Ob")
            inParallel(listOf({ a.sync() }, { b.sync() }))
            a.sync()
            last = fresh
            fresh
        }
        syncAll(a, b)

        val stored = assertNotNull(repository.findList(a.listId)).list.items
        assertTrue(added.all { it in stored })
        assertEquals(listOf("Apple 150 1 [ ]"), a.visible)
        assertEquals(a.state, b.state)
    }

    private fun inParallel(tasks: List<() -> Unit>) {
        val pool = Executors.newFixedThreadPool(tasks.size)
        val start = CountDownLatch(1)
        try {
            val results = tasks.map { task ->
                pool.submit {
                    start.await()
                    task()
                }
            }
            start.countDown()
            results.forEach { it.get(20, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun <T> field(value: T, time: Long, node: String) = CrdtField(value, HybridLogicalClock(time, 0, node))

    private fun item(name: String, time: Long = clock.now, node: String = "x") = ShoppingItem(
        id = UUID.randomUUID().toString(),
        name = field(name, time, node),
        category = field("So", time, node),
        suggestedUnit = field(null, time, node),
        amount = field("1", time, node),
        unit = field("x", time, node),
        checked = field(false, time, node),
        deleted = field(false, time, node),
    )
}
