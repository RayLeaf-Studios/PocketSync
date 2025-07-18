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

    /**
     * Validates a shopping list name.
     *
     * @param name The list name to validate.
     * @throws CommonBadRequestException if the name is blank or exceeds 50 characters.
     */
    fun validateShoppingListName(name: String) {
        when {
            name.isBlank() -> log.warn("List name must not be blank")
            name.length > 50 -> log.warn("List name must be at most 50 characters long")

            else -> return
        }

        throw CommonBadRequestException()
    }
}
