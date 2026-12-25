package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a shopping item.
 *
 * @property id The UUID of the shopping item.
 * @property name The name of the shopping item.
 * @property category The category code of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item, nullable.
 * @property amount The amount of the shopping item, nullable.
 * @property unit The unit of measurement for the shopping item, nullable.
 * @property checked Indicates whether the shopping item is checked or not.
 * @property deleted Indicates whether the shopping item was deleted.
 */
@Serializable
data class ShoppingItemDto(
    val id: String,
    val name: CrdtFieldDto<String>,
    val category: CrdtFieldDto<String>,
    val suggestedUnit: CrdtFieldDto<String?>,
    val amount: CrdtFieldDto<String?>,
    val unit: CrdtFieldDto<String?>,
    val checked: CrdtFieldDto<Boolean>,
    val deleted: CrdtFieldDto<Boolean>,
)
