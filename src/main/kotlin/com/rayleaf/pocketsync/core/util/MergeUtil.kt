package com.rayleaf.pocketsync.core.util

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.Mergeable
import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

/**
 * Merges two objects of the same Mergeable type and returns a new object representing the merged state.
 *
 * It iterates through the properties of the objects. For properties of type `CrdtField`, it merges them
 * based on their Hybrid Logical Clock (HLC). For all other properties, it takes the value from the `second` object.
 *
 * @param T The type of the objects to merge, which must implement Mergeable.
 * @param first The first object.
 * @param second The second object.
 * @return A new object of type T containing the merged properties.
 * @throws IllegalArgumentException if the primary constructor is not found.
 */
fun <T : Mergeable> merge(first: T, second: T): T {
    val kClass = first::class
    val primaryConstructor = kClass.primaryConstructor
        ?: throw IllegalArgumentException("Class ${kClass.simpleName} must have a primary constructor.")

    val propertiesByName = kClass.memberProperties.associateBy { it.name }

    val constructorArgs = primaryConstructor.parameters.associateWith { parameter ->
        val property = propertiesByName[parameter.name]
            ?: throw IllegalArgumentException("No property found for constructor parameter ${parameter.name}")

        val firstValue = (property as KProperty1<T, *>).get(first)
        val secondValue = property.get(second)

        if (firstValue is CrdtField<*> && secondValue is CrdtField<*>) {
            mergeCrdtFields(firstValue, secondValue)
        } else {
            // For non-CrdtField properties, default to the value from the 'second' object.
            secondValue
        }
    }

    return primaryConstructor.callBy(constructorArgs)
}

/**
 * Helper function to safely merge two CrdtField instances.
 * The generic parameter <S> captures the field's type, satisfying the compiler.
 */
private fun <S> mergeCrdtFields(first: CrdtField<S>, second: CrdtField<*>): CrdtField<S> {
    // This cast is safe because we assume both fields are from the same property
    // of two instances of the same class.
    @Suppress("UNCHECKED_CAST")
    val secondCasted = second as CrdtField<S>
    return first.merge(secondCasted)
}
