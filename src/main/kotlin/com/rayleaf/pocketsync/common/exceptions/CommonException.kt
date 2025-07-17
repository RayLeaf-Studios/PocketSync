package com.rayleaf.pocketsync.common.exceptions

/**
 * Base class for all API-related exceptions.
 *
 * This class extends [Exception] and provides constructors to create exceptions with a message and/or cause.
 * It is intended to be used as a base class for more specific API exceptions.
 *
 * @property message The detail message of the exception.
 * @property cause The cause of the exception, if any.
 */
open class CommonException(override val message: String?, override val cause: Throwable?) : Exception(message, cause) {

    /**
     * Default constructor that creates an instance of [CommonException] without any message or cause.
     */
    constructor() : this(null, null)

    /**
     * Constructor that creates an instance of [CommonException] with a specific message.
     *
     * @param message The detail message of the exception.
     */
    constructor(message: String) : this(message, null)

    /**
     * Constructor that creates an instance of [CommonException] with a specific cause.
     *
     * @param cause The cause of the exception, which can be another throwable that led to this exception.
     */
    constructor(cause: Throwable) : this(null, cause)
}
