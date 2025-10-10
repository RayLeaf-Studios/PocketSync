package com.rayleaf.pocketsync.adapters.api.v1.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for a shopping item.
 * Will be replaced in v2, to support CRDTs.
 *
 * @property id The unique identifier of the shopping item.
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item.
 * @property amount The amount of the shopping item.
 * @property unit The unit of the shopping item.
 * @property checked Whether the shopping item is checked or not.
 */
@Serializable
data class ShoppingItemDto(
    val id: String,
    val name: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean,
)
