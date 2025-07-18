package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a shopping item.
 *
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item, nullable.
 * @property amount The amount of the shopping item, nullable.
 * @property unit The unit of measurement for the shopping item, nullable.
 * @property checked Indicates whether the shopping item is checked or not.
 */
@Serializable
data class ShoppingItemDto(
    var name: CrdtFieldDto<String>,
    var suggestedUnit: CrdtFieldDto<String?>,
    var amount: CrdtFieldDto<Float?>,
    var unit: CrdtFieldDto<String?>,
    var checked: CrdtFieldDto<Boolean>,
) {

    /**
     * Creates a new [ShoppingItemDto] with the given primitives.
     */
    constructor(name: String, suggestedUnit: String?, amount: Float?, unit: String?, checked: Boolean) : this(
        CrdtFieldDto(name),
        CrdtFieldDto(suggestedUnit),
        CrdtFieldDto(amount),
        CrdtFieldDto(unit),
        CrdtFieldDto(checked)
    )
}
