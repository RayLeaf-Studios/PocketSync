package com.rayleaf.pocketsync.common.exceptions

/**
 * Exception class representing a bad request in the API.
 *
 * This class extends [CommonException] and is used to indicate that the request made to the API is invalid or malformed.
 * It can be used to provide specific error messages or to wrap other exceptions that occur during request processing.
 *
 * @property message The detail message of the exception, which can provide more context about the bad request.
 * @property cause The cause of the exception, if any, which can be another throwable that led to this exception.
 */
class CommonBadRequestException(override val message: String?, override val cause: Throwable?): CommonException(message, cause) {

    /**
     * Default constructor that creates an instance of [CommonBadRequestException] without any message or cause.
     */
    constructor() : this(null, null)

    /**
     * Constructor that creates an instance of [CommonBadRequestException] with a specific message.
     *
     * @param message The detail message of the exception.
     */
    constructor(message: String) : this(message, null)

    /**
     * Constructor that creates an instance of [CommonBadRequestException] with a specific cause.
     *
     * @param cause The cause of the exception, which can be another throwable that led to this exception.
     */
    constructor(cause: Throwable) : this(null, cause)
}
