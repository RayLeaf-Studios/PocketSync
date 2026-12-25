package com.rayleaf.pocketsync.support

import com.rayleaf.pocketsync.core.model.ShareCode
import com.rayleaf.pocketsync.ports.out.ShareCodeRepository

/**
 * A [ShareCodeRepository] that keeps the codes in memory.
 */
class InMemoryShareCodeRepository : ShareCodeRepository {
    private val codes = mutableListOf<ShareCode>()

    /** How often the next calls of [insert] claim that the code is taken. */
    var refuseInserts = 0

    @Synchronized
    override fun extend(listId: String, expiresAt: Long, now: Long): ShareCode? {
        val present = codes.find { it.listId == listId && it.expiresAt > now } ?: return null
        codes -= present
        return present.copy(expiresAt = expiresAt).also { codes += it }
    }

    @Synchronized
    override fun insert(shareCode: ShareCode, now: Long): Boolean {
        if (refuseInserts > 0) return false.also { refuseInserts-- }

        codes.removeIf { it.expiresAt <= now }
        if (codes.any { it.listId == shareCode.listId || it.code == shareCode.code }) return false
        return codes.add(shareCode)
    }

    @Synchronized
    override fun find(code: String, now: Long): ShareCode? = codes.find { it.code == code && it.expiresAt > now }
}
