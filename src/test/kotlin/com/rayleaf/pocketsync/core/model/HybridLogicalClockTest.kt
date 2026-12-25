package com.rayleaf.pocketsync.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HybridLogicalClockTest {

    @Test
    fun `physical time is compared first, then the counter, then the node id`() {
        val ordered = listOf(
            HybridLogicalClock(1, 9, "z"),
            HybridLogicalClock(2, 0, "a"),
            HybridLogicalClock(2, 0, "b"),
            HybridLogicalClock(2, 1, "a"),
            HybridLogicalClock(3, 0, "a"),
        )

        assertEquals(ordered, ordered.shuffled().sorted())
        ordered.zipWithNext { earlier, later ->
            assertTrue(earlier < later, "$earlier should be before $later")
            assertTrue(later > earlier, "$later should be after $earlier")
        }
    }

    @Test
    fun `a clock always compares as equal to itself`() {
        val clock = HybridLogicalClock(1794855491745, 0, "a")

        repeat(1000) {
            assertEquals(0, clock.compareTo(clock))
            assertEquals(0, clock.compareTo(clock.copy()))
        }
    }

    @Test
    fun `two devices writing in the same millisecond are ordered the same way every time`() {
        val a = HybridLogicalClock(1794855491745, 0, "device-a")
        val b = HybridLogicalClock(1794855491745, 0, "device-b")

        repeat(1000) {
            assertTrue(a < b)
            assertTrue(b > a)
        }
    }
}
