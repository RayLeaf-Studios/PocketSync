package com.rayleaf.pocketsync.adapters.shoppingrepository.model

/**
 * A simplified representation of a shopping item entity.
 * Used for simple data transfers where CRDT fields are not required.
 * Will be deprecated in the future in favor of using [ShoppingItemEntity] directly,
 * when live editing is implemented.
 *
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item.
 * @property amount The amount of the shopping item.
 * @property unit The unit of measurement for the shopping item.
 * @property checked Indicates whether the shopping item is checked or not.
 */
data class SimpleShoppingItemEntity(
    val name: String?,
    val suggestedUnit: String?,
    val amount: Float?,
    val unit: String?,
    val checked: Boolean,
)
