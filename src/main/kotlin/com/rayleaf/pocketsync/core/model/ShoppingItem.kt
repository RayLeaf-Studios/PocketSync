package com.rayleaf.pocketsync.core.model

/**
 * An item of a shopping list. Every property except [id] is a last-writer-wins field, so two devices that
 * change different properties of the same item both keep their change.
 *
 * @property id The UUID of the item, created by the device that added it. It never changes.
 * @property name The name of the item.
 * @property category The category code of the item (PocketPlan's `tag`).
 * @property suggestedUnit The suggested unit for the item (optional).
 * @property amount The amount of the item as entered by the user (optional).
 * @property unit The unit of the item (optional).
 * @property checked Indicates whether the item is checked or not.
 * @property deleted The tombstone: `true` once the item was deleted. Undoing a deletion writes `false`.
 */
data class ShoppingItem(
    val id: String,
    val name: CrdtField<String>,
    val category: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<String?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean>,
    val deleted: CrdtField<Boolean>,
) {

    /**
     * Merges two versions of the same item field by field.
     *
     * @param other Another version of this item.
     * @return The item holding the later write of every field.
     * @throws IllegalArgumentException if [other] is a different item.
     */
    fun merge(other: ShoppingItem): ShoppingItem {
        require(id == other.id) { "Cannot merge item '$id' with item '${other.id}'" }

        return ShoppingItem(
            id = id,
            name = name.merge(other.name),
            category = category.merge(other.category),
            suggestedUnit = suggestedUnit.merge(other.suggestedUnit),
            amount = amount.merge(other.amount),
            unit = unit.merge(other.unit),
            checked = checked.merge(other.checked),
            deleted = deleted.merge(other.deleted),
        )
    }
}
