package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a request is well-formed but breaks a rule of the sync protocol, for example an id that is
 * not a UUID or a value that is too long.
 *
 * @param message Describes the rule that was broken. It is sent to the client.
 */
class InvalidRequestException(message: String) : CommonException(message)
