package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when so many wrong share codes were tried that the server does not look up any for a while.
 *
 * @property retryAfterSeconds How long it takes until codes are looked up again.
 */
class TooManyAttemptsException(val retryAfterSeconds: Long) :
    CommonException("Too many wrong share codes were tried. Try again in $retryAfterSeconds seconds")
