package com.rayleaf.pocketsync.core.model

import kotlinx.serialization.Serializable

/**
 * CrdtField is a data class that represents a field in a CRDT (Conflict-free Replicated Data Type).
 * It consists of a value and a hybrid logical clock (HLC) for versioning.
 *
 * @param T The type of the value.
 * @property value The value of the field.
 * @property hlc The hybrid logical clock, default is the current time.
 */
@Serializable
data class CrdtField<T>(val value: T, val hlc: HybridLogicalClock = HybridLogicalClock.now()) {

    /**
     * Merges this CrdtField with another CrdtField.
     * The merge is based on the hybrid logical clock (HLC).
     *
     * @param other The other CrdtField to merge with.
     * @return The merged CrdtField.
     */
    fun merge(other: CrdtField<T>): CrdtField<T> = if (this.hlc >= other.hlc) this else other
}
