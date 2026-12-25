package com.rayleaf.pocketsync.adapters.shoppingrepository.model

/**
 * Entity representing a shopping item. Its id is the key it is stored under in [ShoppingListEntity.items].
 *
 * @property name The name of the shopping item.
 * @property category The category code of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item.
 * @property amount The amount of the shopping item.
 * @property unit The unit of the shopping item.
 * @property checked Whether the shopping item is checked or not.
 * @property deleted Whether the shopping item was deleted.
 * @property version The version of the shopping list at which this item last changed.
 * @property changedAt The server time of that change, in milliseconds since the epoch.
 */
data class ShoppingItemEntity(
    val name: TextFieldEntity,
    val category: TextFieldEntity,
    val suggestedUnit: TextFieldEntity,
    val amount: TextFieldEntity,
    val unit: TextFieldEntity,
    val checked: FlagFieldEntity,
    val deleted: FlagFieldEntity,
    val version: Long,
    val changedAt: Long,
)
