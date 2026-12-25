package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.common.exceptions.ConcurrentUpdateException
import com.rayleaf.pocketsync.common.exceptions.ListNotFoundException
import com.rayleaf.pocketsync.common.exceptions.ShareCodeNotFoundException
import com.rayleaf.pocketsync.common.exceptions.TooManyAttemptsException
import com.rayleaf.pocketsync.core.model.ShareCode
import com.rayleaf.pocketsync.core.util.ValidationUtil.SHARE_CODE_LENGTH
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateListId
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateShareCode
import com.rayleaf.pocketsync.ports.`in`.ShareCodeService
import com.rayleaf.pocketsync.ports.out.ShareCodeRepository
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import org.koin.core.annotation.Single
import java.security.SecureRandom
import java.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val log = KtorSimpleLogger(ShareCodeServiceImpl::class.java.packageName)

/** Long enough to tell somebody in the morning and have them join in the evening. */
val SHARE_CODE_LIFETIME = 24.hours

/**
 * How many wrong codes may be tried per minute, by everybody together. Unlike a limit per address, this
 * cannot be evaded by using many addresses and needs no trust in the headers of a proxy. While ten codes are
 * valid, somebody guessing without a break needs about a year to hit one of them. The price is that somebody
 * guessing also keeps others from joining with a code; joining with a link still works then.
 */
const val MAX_WRONG_CODES_PER_MINUTE = 20

/** Every attempt but the first means that a random code was taken or that the list just got one. */
private const val MAX_INSERT_ATTEMPTS = 10

/**
 * Implementation of the ShareCodeService interface.
 *
 * A code has to be short enough to be told, and therefore can be guessed, unlike the id of a list. That is
 * why it is only valid for a while and why the number of wrong codes is limited.
 *
 * @property shareCodeRepository The repository for storing the codes.
 * @property shoppingRepository The repository for checking that a list exists.
 * @property clock The source of the server's time.
 */
@Single(binds = [ShareCodeService::class])
class ShareCodeServiceImpl(
    private val shareCodeRepository: ShareCodeRepository,
    private val shoppingRepository: ShoppingRepository,
    private val clock: Clock,
) : ShareCodeService {
    private val random = SecureRandom()
    private val wrongCodes = AttemptLimit(MAX_WRONG_CODES_PER_MINUTE, 1.minutes)

    override fun getShareCode(listId: String): ShareCode {
        validateListId(listId)
        if (shoppingRepository.findList(listId) == null) throw ListNotFoundException(listId)

        val now = clock.millis()
        val expiresAt = now + SHARE_CODE_LIFETIME.inWholeMilliseconds

        repeat(MAX_INSERT_ATTEMPTS) {
            shareCodeRepository.extend(listId, expiresAt, now)?.let { return it }

            val shareCode = ShareCode(randomCode(), listId, expiresAt)
            if (shareCodeRepository.insert(shareCode, now)) return shareCode
        }

        throw ConcurrentUpdateException(listId)
    }

    override fun findListId(code: String): String {
        validateShareCode(code)

        val now = clock.millis()
        val wait = wrongCodes.take(now)
        if (wait > 0) {
            log.warn("Refused to look up a share code, because too many wrong ones were tried")
            // Rounded up, so that a retry after exactly this time is not refused again.
            throw TooManyAttemptsException((wait + 999) / 1000)
        }

        val listId = shareCodeRepository.find(code, now)?.listId
        if (listId == null || shoppingRepository.findList(listId) == null) throw ShareCodeNotFoundException()

        wrongCodes.giveBack()
        return listId
    }

    private fun randomCode() = buildString { repeat(SHARE_CODE_LENGTH) { append(random.nextInt(10)) } }
}
