package com.rayleaf.pocketsync.common.exceptions

/**
 * Exception class representing an internal server error in the API.
 *
 * This class extends [CommonException] and is used to indicate that an unexpected error occurred on the server side.
 * It can be used to provide specific error messages or to wrap other exceptions that occur during request processing.
 *
 * @property message The detail message of the exception, which can provide more context about the internal server error.
 * @property cause The cause of the exception, if any, which can be another throwable that led to this exception.
 */
class CommonInternalServerException(override val message: String?, override val cause: Throwable?): CommonException(message, cause) {

    /**
     * Default constructor that creates an instance of [CommonInternalServerException] without any message or cause.
     */
    constructor() : this(null, null)

    /**
     * Constructor that creates an instance of [CommonInternalServerException] with a specific message.
     *
     * @param message The detail message of the exception.
     */
    constructor(message: String) : this(message, null)

    /**
     * Constructor that creates an instance of [CommonInternalServerException] with a specific cause.
     *
     * @param cause The cause of the exception, which can be another throwable that led to this exception.
     */
    constructor(cause: Throwable) : this(null, cause)
}
