package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a request carries a timestamp that is further ahead of the server's time than the server
 * accepts. Nothing the device sent was applied.
 *
 * @param message Describes the offending timestamp. It is sent to the client.
 */
class ClockAheadException(message: String) : CommonException(message)
