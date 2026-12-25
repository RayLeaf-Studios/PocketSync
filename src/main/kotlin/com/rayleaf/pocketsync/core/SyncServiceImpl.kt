package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.common.exceptions.ConcurrentUpdateException
import com.rayleaf.pocketsync.common.exceptions.InvalidRequestException
import com.rayleaf.pocketsync.common.exceptions.ListNotFoundException
import com.rayleaf.pocketsync.common.exceptions.ResyncRequiredException
import com.rayleaf.pocketsync.core.model.CreateResult
import com.rayleaf.pocketsync.core.model.ListEvent
import com.rayleaf.pocketsync.core.model.ShoppingList
import com.rayleaf.pocketsync.core.model.ShoppingListChanges
import com.rayleaf.pocketsync.core.model.StoredShoppingList
import com.rayleaf.pocketsync.core.model.SyncResult
import com.rayleaf.pocketsync.core.util.ValidationUtil.MAX_ITEMS_PER_LIST
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateChanges
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateCursor
import com.rayleaf.pocketsync.core.util.ValidationUtil.validateListId
import com.rayleaf.pocketsync.ports.`in`.SyncService
import com.rayleaf.pocketsync.ports.out.ListEvents
import com.rayleaf.pocketsync.ports.out.ShoppingRepository
import io.ktor.util.logging.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformWhile
import org.koin.core.annotation.Single
import java.time.Clock

private val log = KtorSimpleLogger(SyncServiceImpl::class.java.packageName)

/**
 * How often a write is attempted before giving up. Each failed attempt means another request changed the
 * list first, so this many requests can write to one list at the same moment and all succeed.
 */
private const val MAX_WRITE_ATTEMPTS = 32

/**
 * Implementation of the SyncService interface for managing shopping lists.
 *
 * Every write reads a list, merges into it and writes it back only if it is still at the version that was
 * read. If it is not, the write starts over with the newer state, so no change is ever lost to a
 * concurrent request.
 *
 * @property shoppingRepository The repository for accessing and managing shopping lists.
 * @property listEvents Where changes are announced to the devices watching a list.
 * @property settings The settings of the sync service.
 * @property clock The source of the server's time.
 */
@Single(binds = [SyncService::class])
class SyncServiceImpl(
    private val shoppingRepository: ShoppingRepository,
    private val listEvents: ListEvents,
    private val settings: SyncSettings,
    private val clock: Clock,
) : SyncService {

    override fun createShoppingList(list: ShoppingList): CreateResult {
        val state = ShoppingListChanges(list.name, list.categoryOrder, list.items.values)
        val now = clock.millis()
        validateListId(list.id)
        validateChanges(state, latestAllowedTime(now))

        repeat(MAX_WRITE_ATTEMPTS) {
            val stored = shoppingRepository.findList(list.id)

            if (stored == null) {
                val created = StoredShoppingList.create(list, now)
                if (shoppingRepository.insertList(created)) {
                    log.info("Created shopping list ${list.id} with ${list.items.size} items")
                    listEvents.publish(list.id, ListEvent.Changed(created.version))
                    return CreateResult(created = true, sync = created.resultFor(null, state, now))
                }
            } else {
                val synced = stored.sync(state, now, settings.tombstoneRetention.inWholeMilliseconds)
                if (write(stored, synced)) return CreateResult(created = false, sync = synced.resultFor(null, state, now))
            }
        }

        throw giveUp(list.id)
    }

    override fun syncShoppingList(listId: String, since: Long?, changes: ShoppingListChanges): SyncResult {
        val now = clock.millis()
        validateListId(listId)
        validateCursor(since)
        validateChanges(changes, latestAllowedTime(now))

        repeat(MAX_WRITE_ATTEMPTS) {
            val stored = shoppingRepository.findList(listId) ?: throw ListNotFoundException(listId)
            if (since != null) requireUsableCursor(stored, since)

            val synced = stored.sync(changes, now, settings.tombstoneRetention.inWholeMilliseconds)
            if (write(stored, synced)) return synced.resultFor(since, changes, now)
        }

        throw giveUp(listId)
    }

    override fun deleteShoppingList(listId: String) {
        validateListId(listId)

        if (!shoppingRepository.deleteList(listId)) throw ListNotFoundException(listId)
        log.info("Deleted shopping list $listId")
        listEvents.publish(listId, ListEvent.Deleted)
    }

    override fun watchShoppingList(listId: String): Flow<ListEvent> {
        validateListId(listId)
        if (shoppingRepository.findList(listId) == null) throw ListNotFoundException(listId)

        return flow {
            listEvents.subscribe(listId).use { subscription ->
                // Read after subscribing: a change in between is then reported twice instead of never.
                emit(shoppingRepository.findList(listId)?.let { ListEvent.Changed(it.version) } ?: ListEvent.Deleted)
                emitAll(subscription.events)
            }
        }.transformWhile { event ->
            emit(event)
            event != ListEvent.Deleted
        }.flowOn(Dispatchers.IO)
    }

    private fun latestAllowedTime(now: Long) = now + settings.maxClockDrift.inWholeMilliseconds

    /**
     * A cursor below [StoredShoppingList.purgedThrough] has missed a deletion the server no longer
     * remembers. A cursor above the list's version was not issued for this state of the list, which happens
     * when the server's data was restored from a backup.
     */
    private fun requireUsableCursor(stored: StoredShoppingList, since: Long) {
        if (since < stored.purgedThrough) {
            throw ResyncRequiredException("The cursor $since is older than deletions the server no longer keeps")
        }
        if (since > stored.version) {
            throw ResyncRequiredException("The cursor $since is ahead of the server, which is at ${stored.version}")
        }
    }

    /**
     * @return `true` if [synced] is now what the repository holds, `false` if the list changed in the
     * meantime and the write has to start over.
     */
    private fun write(stored: StoredShoppingList, synced: StoredShoppingList): Boolean {
        if (synced === stored) return true

        if (synced.list.items.size > MAX_ITEMS_PER_LIST) {
            throw InvalidRequestException("A shopping list may hold at most $MAX_ITEMS_PER_LIST items")
        }

        val written = shoppingRepository.replaceList(synced, expectedVersion = stored.version)
        if (written) listEvents.publish(synced.list.id, ListEvent.Changed(synced.version))
        return written
    }

    private fun giveUp(listId: String): ConcurrentUpdateException {
        log.warn("Gave up writing shopping list $listId after $MAX_WRITE_ATTEMPTS attempts")
        return ConcurrentUpdateException(listId)
    }

    private fun StoredShoppingList.resultFor(since: Long?, sent: ShoppingListChanges, now: Long): SyncResult {
        val sentItems = sent.items.toSet()

        return SyncResult(
            cursor = version,
            serverTime = now,
            name = list.name,
            categoryOrder = list.categoryOrder,
            items = itemsChangedAfter(since).filterNot { it in sentItems },
        )
    }
}
