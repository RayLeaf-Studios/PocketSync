package com.rayleaf.pocketsync.adapters.api.v2.model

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
    var name: CrdtFieldDto<String?>,
    var suggestedUnit: CrdtFieldDto<String?>,
    var amount: CrdtFieldDto<Float?>,
    var unit: CrdtFieldDto<String?>,
    var checked: CrdtFieldDto<Boolean>,
)
