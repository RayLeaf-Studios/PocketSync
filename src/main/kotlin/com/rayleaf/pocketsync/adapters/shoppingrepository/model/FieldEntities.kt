package com.rayleaf.pocketsync.adapters.shoppingrepository.model

/**
 * Entity representing a hybrid logical clock timestamp.
 *
 * @property physicalTime The wall-clock part, in milliseconds since the epoch.
 * @property logicalCounter The logical counter.
 * @property nodeId The id of the installation that created the timestamp.
 */
data class HybridLogicalClockEntity(
    val physicalTime: Long,
    val logicalCounter: Int,
    val nodeId: String,
)

/**
 * Entity representing a last-writer-wins field that holds text.
 *
 * @property value The value of the field. `null` is stored as an absent `value`.
 * @property hlc The timestamp of the write that set the value.
 */
data class TextFieldEntity(val value: String?, val hlc: HybridLogicalClockEntity)

/**
 * Entity representing a last-writer-wins field that holds a flag.
 *
 * @property value The value of the field.
 * @property hlc The timestamp of the write that set the value.
 */
data class FlagFieldEntity(val value: Boolean, val hlc: HybridLogicalClockEntity)

/**
 * Entity representing a last-writer-wins field that holds a list of texts.
 *
 * @property value The value of the field.
 * @property hlc The timestamp of the write that set the value.
 */
data class TextListFieldEntity(val value: List<String>, val hlc: HybridLogicalClockEntity)
