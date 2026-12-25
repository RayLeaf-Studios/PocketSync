package com.rayleaf.pocketsync.adapters.shoppingrepository

import com.rayleaf.pocketsync.core.SyncServiceImpl
import com.rayleaf.pocketsync.core.SyncSettings
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.HybridLogicalClock
import com.rayleaf.pocketsync.core.model.ItemSyncState
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.StoredShoppingList
import com.rayleaf.pocketsync.support.Device
import org.junit.Assume.assumeTrue
import java.time.Clock
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Runs against a real MongoDB and is skipped unless `DB_URL`, `DB_USER`, `DB_PASSWORD` and `DB_NAME` are
 * set, the same variables the server reads. For example:
 *
 * ```
 * podman run -d --rm --name pocketsync-mongo -p 127.0.0.1:27017:27017 \
 *     -e MONGO_INITDB_ROOT_USERNAME=pocket -e MONGO_INITDB_ROOT_PASSWORD=pocket docker.io/library/mongo:7
 * DB_URL=localhost:27017 DB_USER=pocket DB_PASSWORD=pocket DB_NAME=pocketsync_test ./gradlew test
 * ```
 */
class ShoppingRepositoryImplIntegrationTest {

    @BeforeTest
    fun requireDatabase() {
        assumeTrue(
            "DB_URL, DB_USER, DB_PASSWORD and DB_NAME are not all set",
            listOf("DB_URL", "DB_USER", "DB_PASSWORD", "DB_NAME").all { System.getenv(it) != null },
        )
    }

    @Test
    fun `a list comes back exactly as it was stored`() {
        val stored = storedList(
            categoryOrder = field(listOf("Ob", "Km", "So"), 7),
            items = listOf(
                item("Milk", amount = "1", unit = "l", suggestedUnit = "l"),
                item("Bread", amount = null, unit = null, suggestedUnit = null),
                item("", amount = "", unit = "", checked = true, deleted = true),
                item("Crème fraîche 🥛 \$a.b", amount = "9999", unit = "x", time = Long.MAX_VALUE - 1, counter = Int.MAX_VALUE),
            ),
        ).copy(version = 41, purgedThrough = 17)

        assertTrue(repository.insertList(stored))

        assertEquals(stored, repository.findList(stored.list.id))
    }

    @Test
    fun `a list without a category order and without items comes back as it was stored`() {
        val stored = storedList(categoryOrder = null, items = emptyList())

        assertTrue(repository.insertList(stored))

        assertEquals(stored, repository.findList(stored.list.id))
    }

    @Test
    fun `a list that is not stored is not found`() {
        assertNull(repository.findList(UUID.randomUUID().toString()))
    }

    @Test
    fun `inserting an id a second time is refused and leaves the first list alone`() {
        val first = storedList(items = listOf(item("Milk")))
        val second = first.copy(list = first.list.copy(name = field("Other", 9)), version = 5)

        assertTrue(repository.insertList(first))
        assertFalse(repository.insertList(second))

        assertEquals(first, repository.findList(first.list.id))
    }

    @Test
    fun `a list is replaced only if it is still at the expected version`() {
        val original = storedList(items = listOf(item("Milk")))
        val changed = original.copy(list = original.list.copy(name = field("Party", 9)), version = 2)
        val stale = original.copy(list = original.list.copy(name = field("Too late", 10)), version = 2)
        repository.insertList(original)

        assertTrue(repository.replaceList(changed, expectedVersion = 1))
        assertFalse(repository.replaceList(stale, expectedVersion = 1))

        assertEquals(changed, repository.findList(original.list.id))
    }

    @Test
    fun `replacing a list that is not stored is refused and stores nothing`() {
        val missing = storedList(items = listOf(item("Milk")))

        assertFalse(repository.replaceList(missing, expectedVersion = 1))

        assertNull(repository.findList(missing.list.id))
    }

    @Test
    fun `a deleted list is gone and cannot be deleted again`() {
        val stored = storedList(items = listOf(item("Milk")))
        repository.insertList(stored)

        assertTrue(repository.deleteList(stored.list.id))

        assertNull(repository.findList(stored.list.id))
        assertFalse(repository.deleteList(stored.list.id))
        assertFalse(repository.replaceList(stored.copy(version = 2), expectedVersion = 1))
    }

    @Test
    fun `twenty devices adding an item at the same instant all succeed`() {
        val a = Device("a", Clock.systemUTC(), service)
        a.newList("Groceries")
        a.share()
        val devices = List(20) { index -> Device("d$index", Clock.systemUTC(), service).also { it.join(a.listId) } }
        devices.forEachIndexed { index, device -> device.add("Fruit $index", category = "Ob") }

        inParallel(devices.map { device -> { device.sync() } })
        a.sync()

        assertEquals((0 until 20).map { "Fruit $it" }.toSet(), a.state.items.values.map { it.name.value }.toSet())
        assertEquals(21, repository.findList(a.listId)?.version)
    }

    @Test
    fun `an add that races with the deletion of the last item of its category is never lost`() {
        val a = Device("a", Clock.systemUTC(), service)
        a.newList("Groceries")
        var last = a.add("Apple", category = "Ob")
        a.share()
        val b = Device("b", Clock.systemUTC(), service).also { it.join(a.listId) }

        val added = (1..50).map { round ->
            a.delete(last)
            val fresh = b.add("Apple $round", category = "Ob")
            inParallel(listOf({ a.sync() }, { b.sync() }))
            a.sync()
            last = fresh
            fresh
        }
        b.sync()

        val stored = assertNotNull(repository.findList(a.listId)).list.items
        assertTrue(added.all { it in stored })
        assertEquals(listOf("Apple 50 1 [ ]"), a.visible)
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

    private fun <T> field(value: T, time: Long, counter: Int = 0) =
        CrdtField(value, HybridLogicalClock(time, counter, "node-a_1"))

    private fun item(
        name: String,
        amount: String? = "1",
        unit: String? = "x",
        suggestedUnit: String? = null,
        checked: Boolean = false,
        deleted: Boolean = false,
        time: Long = 1794855491745,
        counter: Int = 0,
    ) = ShoppingItem(
        id = UUID.randomUUID().toString(),
        name = field(name, time, counter),
        category = field("Km", time + 1, counter),
        suggestedUnit = field(suggestedUnit, time + 2, counter),
        amount = field(amount, time + 3, counter),
        unit = field(unit, time + 4, counter),
        checked = field(checked, time + 5, counter),
        deleted = field(deleted, time + 6, counter),
    )

    private fun storedList(
        categoryOrder: CrdtField<List<String>>? = null,
        items: List<ShoppingItem>,
    ): StoredShoppingList {
        val list = ShoppingList(UUID.randomUUID().toString(), field("Groceries", 5), categoryOrder, items.associateBy { it.id })

        return StoredShoppingList(
            list = list,
            version = 1,
            purgedThrough = 0,
            itemStates = items.withIndex().associate { (index, item) ->
                item.id to ItemSyncState(version = index + 1L, changedAt = 1794855491745 + index)
            },
        )
    }

    private companion object {
        val repository by lazy { ShoppingRepositoryImpl() }
        val service by lazy { SyncServiceImpl(repository, SyncSettings(), Clock.systemUTC()) }
    }
}
