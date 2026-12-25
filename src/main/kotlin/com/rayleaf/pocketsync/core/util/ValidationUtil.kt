package com.rayleaf.pocketsync.core.util

import com.rayleaf.pocketsync.common.exceptions.ClockAheadException
import com.rayleaf.pocketsync.common.exceptions.InvalidRequestException
import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.HybridLogicalClock
import com.rayleaf.pocketsync.core.model.ShoppingItem
import com.rayleaf.pocketsync.core.model.ShoppingListChanges

/**
 * Utility object for validation functions used in the core module.
 *
 * The limits are deliberately wider than what PocketPlan lets a user enter. They exist to keep a list
 * within what the storage can hold, not to check the app's input rules. Category codes are not checked
 * against a fixed set, so a newer app can introduce codes this server has never heard of.
 */
object ValidationUtil {
    const val MAX_LIST_NAME_LENGTH = 50
    const val MAX_ITEM_NAME_LENGTH = 200
    const val MAX_SHORT_TEXT_LENGTH = 32
    const val MAX_CATEGORIES = 200
    const val MAX_ITEMS_PER_LIST = 5000
    const val SHARE_CODE_LENGTH = 8

    private val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val nodeId = Regex("[A-Za-z0-9_-]{1,64}")
    private val shareCode = Regex("[0-9]{$SHARE_CODE_LENGTH}")

    /**
     * Validates the id of a shopping list.
     *
     * @param id The id to validate.
     * @throws InvalidRequestException if the id is not a UUID in lowercase.
     */
    fun validateListId(id: String) = validateUuid(id, "The list id")

    /**
     * Validates a share code.
     *
     * @param code The code to validate.
     * @throws InvalidRequestException if the code cannot be one, whatever lists there are.
     */
    fun validateShareCode(code: String) {
        if (!shareCode.matches(code)) invalid("A share code has $SHARE_CODE_LENGTH digits and nothing else")
    }

    /**
     * Validates the cursor a device sent.
     *
     * @param since The cursor to validate, or `null` if the device sent none.
     * @throws InvalidRequestException if the cursor is negative.
     */
    fun validateCursor(since: Long?) {
        if (since != null && since < 0) invalid("'since' must not be negative")
    }

    /**
     * Validates the changes a device sent.
     *
     * @param changes The changes to validate.
     * @param latestAllowedTime The latest wall-clock time a timestamp may carry, in milliseconds since the
     * epoch.
     * @throws InvalidRequestException if an id, a value or a timestamp is malformed.
     * @throws ClockAheadException if a timestamp is later than [latestAllowedTime].
     */
    fun validateChanges(changes: ShoppingListChanges, latestAllowedTime: Long) {
        if (changes.items.size > MAX_ITEMS_PER_LIST) invalid("A request may carry at most $MAX_ITEMS_PER_LIST items")

        changes.name?.let {
            validateClock(it, "the list name", latestAllowedTime)
            if (it.value.isBlank()) invalid("The list name must not be blank")
            validateLength(it.value, MAX_LIST_NAME_LENGTH, "The list name")
        }

        changes.categoryOrder?.let {
            validateClock(it, "the category order", latestAllowedTime)
            if (it.value.size > MAX_CATEGORIES) invalid("The category order may hold at most $MAX_CATEGORIES codes")
            it.value.forEach { code -> validateCategory(code, "A code in the category order") }
        }

        changes.items.forEach { validateItem(it, latestAllowedTime) }
    }

    private fun validateItem(item: ShoppingItem, latestAllowedTime: Long) {
        validateUuid(item.id, "The item id")
        val subject = "item '${item.id}'"

        validateClock(item.name, "the name of $subject", latestAllowedTime)
        validateClock(item.category, "the category of $subject", latestAllowedTime)
        validateClock(item.suggestedUnit, "the suggested unit of $subject", latestAllowedTime)
        validateClock(item.amount, "the amount of $subject", latestAllowedTime)
        validateClock(item.unit, "the unit of $subject", latestAllowedTime)
        validateClock(item.checked, "the checked flag of $subject", latestAllowedTime)
        validateClock(item.deleted, "the deleted flag of $subject", latestAllowedTime)

        validateLength(item.name.value, MAX_ITEM_NAME_LENGTH, "The name of $subject")
        validateCategory(item.category.value, "The category of $subject")
        validateLength(item.suggestedUnit.value, MAX_SHORT_TEXT_LENGTH, "The suggested unit of $subject")
        validateLength(item.amount.value, MAX_SHORT_TEXT_LENGTH, "The amount of $subject")
        validateLength(item.unit.value, MAX_SHORT_TEXT_LENGTH, "The unit of $subject")
    }

    private fun validateClock(field: CrdtField<*>, subject: String, latestAllowedTime: Long) {
        val hlc: HybridLogicalClock = field.hlc

        if (hlc.physicalTime < 0) invalid("The timestamp of $subject has a negative physicalTime")
        if (hlc.logicalCounter < 0) invalid("The timestamp of $subject has a negative logicalCounter")
        if (!nodeId.matches(hlc.nodeId)) {
            invalid("The timestamp of $subject has a nodeId that is not 1 to 64 characters of A-Z, a-z, 0-9, '_' or '-'")
        }
        if (hlc.physicalTime > latestAllowedTime) {
            throw ClockAheadException(
                "The timestamp of $subject (${hlc.physicalTime}) is too far ahead of the server's time"
            )
        }
    }

    private fun validateCategory(code: String, subject: String) {
        if (code.isBlank()) invalid("$subject must not be blank")
        validateLength(code, MAX_SHORT_TEXT_LENGTH, subject)
    }

    private fun validateLength(value: String?, max: Int, subject: String) {
        if (value != null && value.length > max) invalid("$subject must be at most $max characters long")
    }

    private fun validateUuid(id: String, subject: String) {
        if (!uuid.matches(id)) invalid("$subject must be a UUID in lowercase, but is '${id.take(64)}'")
    }

    private fun invalid(message: String): Nothing = throw InvalidRequestException(message)
}
