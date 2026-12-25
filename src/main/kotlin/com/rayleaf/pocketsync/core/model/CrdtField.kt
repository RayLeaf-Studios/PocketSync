package com.rayleaf.pocketsync.core.model

/**
 * A last-writer-wins register: a value together with the timestamp of the write that set it.
 *
 * @param T The type of the value. The tie-break in [merge] is defined for `String`, `Boolean`, lists of
 * those, and `null`.
 * @property value The value of the field.
 * @property hlc The timestamp of the write that set [value].
 */
data class CrdtField<T>(val value: T, val hlc: HybridLogicalClock) {

    /**
     * Returns whichever of the two fields was written later.
     *
     * If both carry the same timestamp but different values, which can only happen when two installations
     * share a node id, the greater value wins. The result therefore never depends on the order of the
     * arguments: `a.merge(b) == b.merge(a)`.
     *
     * @param other The field to merge with.
     * @return The winning field.
     */
    fun merge(other: CrdtField<T>): CrdtField<T> {
        val byClock = hlc.compareTo(other.hlc)

        return when {
            byClock > 0 -> this
            byClock < 0 -> other
            compareTied(value, other.value) >= 0 -> this
            else -> other
        }
    }
}

/**
 * A total order on field values, used only to break a tie between identical timestamps.
 * `null` sorts first, strings compare by UTF-16 code unit and lists compare element by element.
 */
private fun compareTied(first: Any?, second: Any?): Int = when {
    first == second -> 0
    first == null -> -1
    second == null -> 1
    first is Boolean && second is Boolean -> first.compareTo(second)
    first is String && second is String -> first.compareTo(second)
    first is List<*> && second is List<*> -> compareLists(first, second)
    else -> first.toString().compareTo(second.toString())
}

private fun compareLists(first: List<*>, second: List<*>): Int {
    for (index in 0 until minOf(first.size, second.size)) {
        val byElement = compareTied(first[index], second[index])
        if (byElement != 0) return byElement
    }

    return first.size.compareTo(second.size)
}
