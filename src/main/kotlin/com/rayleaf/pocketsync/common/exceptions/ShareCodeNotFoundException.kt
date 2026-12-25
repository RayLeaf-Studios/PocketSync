package com.rayleaf.pocketsync.common.exceptions

/**
 * Thrown when a share code does not stand for a shopping list, either because it never did, because it
 * expired or because the list was deleted. The answer does not tell which, and does not repeat the code.
 */
class ShareCodeNotFoundException : CommonException("There is no shopping list with this share code, or the code expired")
