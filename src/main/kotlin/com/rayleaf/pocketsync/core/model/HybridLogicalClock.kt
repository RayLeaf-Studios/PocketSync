package com.rayleaf.pocketsync.core.model

/**
 * A hybrid logical clock (HLC) timestamp. Devices create one for every field they write; the server only
 * compares them and never creates one itself.
 *
 * Timestamps are totally ordered by [physicalTime], then [logicalCounter], then [nodeId]. Two timestamps
 * compare as equal only if all three parts are equal, so every replica orders any two writes the same way.
 *
 * @property physicalTime The wall-clock part, in milliseconds since the epoch.
 * @property logicalCounter Distinguishes writes a device makes while its wall-clock part does not advance.
 * @property nodeId Identifies the installation that created the timestamp.
 */
data class HybridLogicalClock(
    val physicalTime: Long,
    val logicalCounter: Int,
    val nodeId: String,
) : Comparable<HybridLogicalClock> {

    override fun compareTo(other: HybridLogicalClock): Int = ORDER.compare(this, other)

    private companion object {
        val ORDER: Comparator<HybridLogicalClock> = compareBy(
            { it.physicalTime },
            { it.logicalCounter },
            { it.nodeId },
        )
    }
}
