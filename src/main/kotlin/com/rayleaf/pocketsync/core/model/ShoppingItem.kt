package com.rayleaf.pocketsync.core.model

/**
 * Represents an item in a shopping list, containing details such as name, suggested unit,
 * amount, unit, and whether it is checked.
 *
 * @property id The unique identifier of the shopping item.
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the item (optional).
 * @property amount The amount of the item (optional).
 * @property unit The unit of the item (optional).
 * @property checked Indicates whether the item is checked or not.
 */
data class ShoppingItem(
    val id: String,
    var name: CrdtField<String>,
    var suggestedUnit: CrdtField<String?>,
    var amount: CrdtField<Float?>,
    var unit: CrdtField<String?>,
    var checked: CrdtField<Boolean>,
) : Mergeable
