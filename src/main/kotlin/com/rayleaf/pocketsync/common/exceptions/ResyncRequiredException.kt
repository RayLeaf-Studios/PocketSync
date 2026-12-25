package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a device's cursor cannot be served: it is older than a deletion the server no longer
 * remembers, or it is ahead of the server. Nothing the device sent was applied. The device has to fetch the
 * full list, drop the items it holds that the server does not, and sync again.
 *
 * @param message Describes why the cursor cannot be served. It is sent to the client.
 */
class ResyncRequiredException(message: String) : CommonException(message)
