package com.rayleaf.pocketsync.adapters.shoppingrepository.mapper

import com.rayleaf.pocketsync.adapters.shoppingrepository.model.FlagFieldEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.HybridLogicalClockEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.TextFieldEntity
import com.rayleaf.pocketsync.adapters.shoppingrepository.model.TextListFieldEntity
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.HybridLogicalClock

/**
 * Mapper object for converting between CrdtField and the field entities.
 */
object FieldMapper {

    /**
     * Converts a text CrdtField to a TextFieldEntity.
     */
    @JvmName("textToEntity")
    fun CrdtField<out String?>.toEntity() = TextFieldEntity(value, hlc.toEntity())

    /**
     * Converts a flag CrdtField to a FlagFieldEntity.
     */
    @JvmName("flagToEntity")
    fun CrdtField<Boolean>.toEntity() = FlagFieldEntity(value, hlc.toEntity())

    /**
     * Converts a text list CrdtField to a TextListFieldEntity.
     */
    @JvmName("textListToEntity")
    fun CrdtField<List<String>>.toEntity() = TextListFieldEntity(value, hlc.toEntity())

    /**
     * Converts a TextFieldEntity to a CrdtField whose value may be absent.
     */
    fun TextFieldEntity.toCore(): CrdtField<String?> = CrdtField(value, hlc.toCore())

    /**
     * Converts a TextFieldEntity to a CrdtField whose value is always present.
     *
     * @throws IllegalStateException if the stored field has no value.
     */
    fun TextFieldEntity.toRequiredCore(): CrdtField<String> =
        CrdtField(checkNotNull(value) { "A stored field that must have a value has none" }, hlc.toCore())

    /**
     * Converts a FlagFieldEntity to a CrdtField.
     */
    fun FlagFieldEntity.toCore(): CrdtField<Boolean> = CrdtField(value, hlc.toCore())

    /**
     * Converts a TextListFieldEntity to a CrdtField.
     */
    fun TextListFieldEntity.toCore(): CrdtField<List<String>> = CrdtField(value, hlc.toCore())

    private fun HybridLogicalClock.toEntity() = HybridLogicalClockEntity(physicalTime, logicalCounter, nodeId)

    private fun HybridLogicalClockEntity.toCore() = HybridLogicalClock(physicalTime, logicalCounter, nodeId)
}
