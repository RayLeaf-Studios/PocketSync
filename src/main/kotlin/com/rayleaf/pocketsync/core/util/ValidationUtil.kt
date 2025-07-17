package com.rayleaf.pocketsync.core.util

import com.rayleaf.pocketsync.common.exceptions.CommonBadRequestException
import io.ktor.util.logging.*

private val log = KtorSimpleLogger("com.rayleaf.pocketsync.core.util.ValidationUtil")

/**
 * Utility object for validation functions used in the core module.
 *
 * This object contains functions to validate various parameters such as usernames, units, and amounts.
 * It throws [CommonBadRequestException] when validation fails.
 */
object ValidationUtil {

    fun validateShoppingListName(name: String) {
        when {
            name.isBlank() -> log.warn("Username must not be blank")
            name.length >= 50 -> log.warn("Username must be less than 50")
            else -> return
        }

        throw CommonBadRequestException()
    }

    fun validateUnit(unit: String?): Boolean {
        return unit == null || (unit.isNotBlank() && unit.length <= 50)
    }

    fun validateAmount(amount: Float?): Boolean {
        return amount == null || (amount >= 0)
    }
}
