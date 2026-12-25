package com.rayleaf.pocketsync.adapters.sharecoderepository

import com.mongodb.ErrorCategory
import com.mongodb.MongoWriteException
import com.mongodb.client.model.Filters.and
import com.mongodb.client.model.Filters.eq
import com.mongodb.client.model.Filters.gt
import com.mongodb.client.model.Filters.lte
import com.mongodb.client.model.Filters.or
import com.mongodb.client.model.FindOneAndUpdateOptions
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes.ascending
import com.mongodb.client.model.ReturnDocument
import com.mongodb.client.model.Updates.set
import com.rayleaf.pocketsync.adapters.mongo.MongoConnection
import com.rayleaf.pocketsync.adapters.sharecoderepository.model.ShareCodeEntity
import com.rayleaf.pocketsync.core.model.ShareCode
import com.rayleaf.pocketsync.ports.out.ShareCodeRepository
import org.koin.core.annotation.Single
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Implementation of [ShareCodeRepository] that keeps every share code as one MongoDB document.
 *
 * Two unique indexes, the one on the document's id and the one on the code, decide between requests that
 * insert at the same moment. MongoDB deletes expired codes about once a minute; until then, every operation
 * here ignores them.
 */
@Single(binds = [ShareCodeRepository::class])
class ShareCodeRepositoryImpl(connection: MongoConnection) : ShareCodeRepository {
    private val shareCodeCollection = connection.database.getCollection<ShareCodeEntity>(COLLECTION)

    init {
        shareCodeCollection.createIndex(ascending(CODE), IndexOptions().unique(true))
        shareCodeCollection.createIndex(ascending(EXPIRES_AT), IndexOptions().expireAfter(0, TimeUnit.SECONDS))
    }

    override fun extend(listId: String, expiresAt: Long, now: Long): ShareCode? =
        shareCodeCollection.findOneAndUpdate(
            and(eq(ID, listId), gt(EXPIRES_AT, Instant.ofEpochMilli(now))),
            set(EXPIRES_AT, Instant.ofEpochMilli(expiresAt)),
            FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER),
        )?.toCore()

    override fun insert(shareCode: ShareCode, now: Long): Boolean {
        val inTheWay = or(eq(ID, shareCode.listId), eq(CODE, shareCode.code))
        shareCodeCollection.deleteMany(and(inTheWay, lte(EXPIRES_AT, Instant.ofEpochMilli(now))))

        return try {
            shareCodeCollection.insertOne(shareCode.toEntity())
            true
        } catch (e: MongoWriteException) {
            if (e.error.category != ErrorCategory.DUPLICATE_KEY) throw e
            false
        }
    }

    override fun find(code: String, now: Long): ShareCode? =
        shareCodeCollection.find(and(eq(CODE, code), gt(EXPIRES_AT, Instant.ofEpochMilli(now)))).firstOrNull()?.toCore()

    private fun ShareCodeEntity.toCore() = ShareCode(code, listId, expiresAt.toEpochMilli())

    private fun ShareCode.toEntity() = ShareCodeEntity(listId, code, Instant.ofEpochMilli(expiresAt))

    private companion object {
        const val COLLECTION = "share_codes"
        const val ID = "_id"
        val CODE = ShareCodeEntity::code.name
        val EXPIRES_AT = ShareCodeEntity::expiresAt.name
    }
}
