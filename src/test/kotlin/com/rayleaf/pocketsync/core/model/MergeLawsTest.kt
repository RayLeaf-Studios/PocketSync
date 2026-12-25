package com.rayleaf.pocketsync.core.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks the three laws a merge has to satisfy for replicas to converge, on randomly generated states:
 *
 * - commutative: `merge(a, b) == merge(b, a)`
 * - associative: `merge(a, merge(b, c)) == merge(merge(a, b), c)`
 * - idempotent: `merge(a, a) == a`
 *
 * The generator draws timestamps and values from very small pools, so that equal timestamps with different
 * values, the case that needs a tie-break, come up constantly.
 */
class MergeLawsTest {
    private val cases = 5000

    @Test
    fun `item merge is commutative, associative and idempotent`() {
        val random = Random(20261116)

        repeat(cases) { case ->
            val (a, b, c) = List(3) { random.item("item") }

            assertEquals(a.merge(b), b.merge(a), "commutative, case $case")
            assertEquals(a.merge(b.merge(c)), a.merge(b).merge(c), "associative, case $case")
            assertEquals(a, a.merge(a), "idempotent, case $case")
        }
    }

    @Test
    fun `list merge is commutative, associative and idempotent`() {
        val random = Random(20261117)

        repeat(cases) { case ->
            val (a, b, c) = List(3) { random.list() }

            assertEquals(a.merge(b), b.merge(a), "commutative, case $case")
            assertEquals(a.merge(b.merge(c)), a.merge(b).merge(c), "associative, case $case")
            assertEquals(a, a.merge(a), "idempotent, case $case")
        }
    }

    @Test
    fun `replicas that receive the same states in any order, any number of times, end up equal`() {
        val random = Random(20261118)

        repeat(500) { case ->
            val states = List(6) { random.list() }

            val replicas = List(4) {
                val deliveries = (states + states.filter { random.nextBoolean() }).shuffled(random)
                deliveries.reduce(ShoppingList::merge)
            }

            replicas.forEach { assertEquals(replicas.first(), it, "case $case") }
        }
    }

    @Test
    fun `additions made on two devices both survive, whichever way the lists are merged`() {
        val base = ShoppingList("list", field("Weekend", 1), null, mapOf("milk" to item("milk", "Milk", 1)))
        val onA = base.copy(items = base.items + ("butter" to item("butter", "Butter", 2, node = "a")))
        val onB = base.copy(items = base.items + ("cheese" to item("cheese", "Cheese", 2, node = "b")))

        assertEquals(setOf("milk", "butter", "cheese"), onA.merge(onB).items.keys)
        assertEquals(onA.merge(onB), onB.merge(onA))
    }

    @Test
    fun `edits to different fields of one item both survive`() {
        val original = item("apples", "Apples", 1)
        val renamedOnA = original.copy(name = field("Green apples", 2, node = "a"))
        val checkedOnB = original.copy(checked = field(true, 3, node = "b"))

        val merged = renamedOnA.merge(checkedOnB)

        assertEquals("Green apples", merged.name.value)
        assertEquals(true, merged.checked.value)
        assertEquals(merged, checkedOnB.merge(renamedOnA))
    }

    private fun <T> field(value: T, time: Long, node: String = "a") =
        CrdtField(value, HybridLogicalClock(time, 0, node))

    private fun item(id: String, name: String, time: Long, node: String = "a") = ShoppingItem(
        id = id,
        name = field(name, time, node),
        category = field("So", time, node),
        suggestedUnit = field(null, time, node),
        amount = field("1", time, node),
        unit = field("x", time, node),
        checked = field(false, time, node),
        deleted = field(false, time, node),
    )

    private fun Random.clock() = HybridLogicalClock(nextLong(1, 4), nextInt(0, 2), listOf("a", "b").random(this))

    private fun <T> Random.field(vararg values: T) = CrdtField(values.random(this), clock())

    private fun Random.item(id: String) = ShoppingItem(
        id = id,
        name = field("Milk", "Oat milk", ""),
        category = field("So", "Km", "Ob"),
        suggestedUnit = field(null, "g", "null"),
        amount = field(null, "", "1", "2"),
        unit = field(null, "x", "kg"),
        checked = field(true, false),
        deleted = field(true, false),
    )

    private fun Random.list() = ShoppingList(
        id = "list",
        name = field("Party", "Weekend"),
        categoryOrder = if (nextBoolean()) null else field(emptyList(), listOf("Ob"), listOf("Ob", "Km"), listOf("Km", "Ob")),
        items = listOf("one", "two", "three", "four").filter { nextBoolean() }.associateWith { item(it) },
    )
}
