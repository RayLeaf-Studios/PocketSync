package com.rayleaf.pocketsync.common.errors

/**
 * Custom error class for handling environment variable-related errors.
 *
 * This class extends [Error] and provides constructors to create an error with a message and/or cause.
 * It is intended to be used when there are issues related to environment variables, such as missing or invalid values.
 *
 * @property message The detail message of the error.
 * @property cause The cause of the error, if any.
 */
class EnvVarError(override val message: String?, override val cause: Throwable?) : Error(message, cause) {

    /**
     * Default constructor that creates an instance of [EnvVarError] without any message or cause.
     */
    constructor() : this(null, null)

    /**
     * Constructor that creates an instance of [EnvVarError] with a specific message.
     *
     * @param message The detail message of the error.
     */
    constructor(message: String) : this(message, null)

    /**
     * Constructor that creates an instance of [EnvVarError] with a specific cause.
     *
     * @param cause The cause of the error, which can be another throwable that led to this error.
     */
    constructor(cause: Throwable) : this(null, cause)
}
