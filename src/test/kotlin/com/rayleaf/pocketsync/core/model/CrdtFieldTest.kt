package com.rayleaf.pocketsync.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CrdtFieldTest {
    private val early = HybridLogicalClock(1000, 0, "a")
    private val late = HybridLogicalClock(1000, 1, "a")

    @Test
    fun `the later write wins in either direction`() {
        val first = CrdtField("Milk", early)
        val second = CrdtField("Oat milk", late)

        assertEquals(second, first.merge(second))
        assertEquals(second, second.merge(first))
    }

    @Test
    fun `equal timestamps with different values give the same winner in either direction`() {
        val pairs: List<Pair<Any?, Any?>> = listOf(
            "Apples" to "Pears",
            null to "x",
            null to "null",
            "" to null,
            true to false,
            listOf("Ob", "Km") to listOf("Km", "Ob"),
            listOf("Ob") to listOf("Ob", "Km"),
            emptyList<String>() to listOf("Ob"),
        )

        pairs.forEach { (one, other) ->
            val first = CrdtField(one, early)
            val second = CrdtField(other, early)

            repeat(100) { assertEquals(first.merge(second), second.merge(first), "for $one and $other") }
        }
    }

    @Test
    fun `merging a field with itself changes nothing`() {
        val field = CrdtField<String?>(null, early)

        assertEquals(field, field.merge(field))
        assertEquals(field, field.merge(field.copy()))
    }
}
