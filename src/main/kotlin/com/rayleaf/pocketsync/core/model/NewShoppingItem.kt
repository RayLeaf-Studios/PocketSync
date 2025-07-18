package com.rayleaf.pocketsync.core.model

/**
 * Represents a new shopping item to be added to a shopping list.
 *
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the item, if any.
 * @property amount The amount of the item, if specified.
 * @property unit The unit of measurement for the item, if specified.
 * @property checked Indicates whether the item is checked or not.
 */
data class NewShoppingItem(
    val name: String,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean = false,
)
