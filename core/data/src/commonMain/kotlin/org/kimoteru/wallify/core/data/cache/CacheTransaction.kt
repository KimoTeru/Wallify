package org.kimoteru.wallify.core.data.cache

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import org.kimoteru.wallify.core.database.AppDatabase
import org.koin.core.annotation.Singleton

/** Saves several writes of the cache as one: all of them or none, and open lists reload once. */
fun interface CacheTransaction {
    /** Runs [block], which only writes to the database: a request to the backend in it would hold up other writes. */
    suspend fun run(block: suspend () -> Unit)
}

/** The writer connection of Room keeps the transaction; the queries of the DAOs called inside join it. */
@Singleton
class RoomCacheTransaction(private val database: AppDatabase) : CacheTransaction {
    override suspend fun run(block: suspend () -> Unit) {
        database.useWriterConnection { connection -> connection.immediateTransaction { block() } }
    }
}