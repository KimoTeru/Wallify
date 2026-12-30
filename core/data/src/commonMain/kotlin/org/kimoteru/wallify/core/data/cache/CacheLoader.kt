package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.CancellationException
import org.kimoteru.wallify.core.database.dao.ListDao
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity
import org.kimoteru.wallify.core.platform.time.TimeProvider
import org.koin.core.annotation.Singleton
import kotlin.time.Duration

/**
 * The loading runs on `dispatchers.io` of the calling repository: the screens collect on the main thread, where a page
 * decoded during a scroll drops frames.
 */
@Singleton
class CacheLoader(
    internal val listDao: ListDao,
    private val budget: RequestBudget,
    private val time: TimeProvider,
    internal val transaction: CacheTransaction
) {

    fun now(): Long = time.nowEpochMillis()

    fun isFresh(savedAtEpochMillis: Long, ttl: Duration): Boolean {
        if (ttl <= Duration.ZERO) return false
        val age = now() - savedAtEpochMillis
        return age in 0 until ttl.inWholeMilliseconds
    }

    internal suspend fun isFresh(key: String, ttl: Duration): Boolean {
        val updatedAt = listDao.getUpdatedAt(key)
        return updatedAt != null && isFresh(updatedAt, ttl)
    }

    /**
     * Takes a place of the [RequestBudget]: ask once per request and send it after `true`. Without saved data there is
     * nothing to show, and a list without an age was invalidated by a change of the user: both are always loaded.
     */
    internal suspend fun tryTakeLoad(
        key: String,
        ttl: Duration,
        hasSaved: Boolean,
        policy: LoadPolicy = LoadPolicy.Background
    ): Boolean {
        val updatedAt = listDao.getUpdatedAt(key)
        return when {
            hasSaved && policy == LoadPolicy.OnceOnly -> false
            updatedAt != null && isFresh(updatedAt, ttl) -> false
            policy == LoadPolicy.OpenedByUser -> true
            hasSaved && updatedAt != null -> budget.tryTake()
            else -> {
                budget.take()
                true
            }
        }
    }

    /** A failing write only costs one request later. */
    internal suspend fun markLoaded(key: String) {
        saveQuietly { listDao.upsertState(ListStateEntity(listKey = key, updatedAtEpochMillis = now())) }
    }

    /** A failing write must not turn a good answer of the backend into an error. */
    internal suspend fun saveQuietly(block: suspend () -> Unit) = ignoringFailure(block)
}

internal enum class LoadPolicy {
    Background,

    /** Refreshed every time: a photo the user has opened is what the requests are saved for. */
    OpenedByUser,

    /** Not refreshed at all: the row a list has saved already holds everything the screen shows. */
    OnceOnly
}

internal suspend fun ignoringFailure(block: suspend () -> Unit) {
    try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        // The answer is still correct, it is just not saved; the next request saves it.
    }
}

/**
 * The first rows are replaced in place, so the list on screen is never empty in between. Rows that already hold the
 * same ids are not written: any write invalidates every list on screen, and a reload loses its scroll position.
 * A refresh that brings the same whole page ([canKeepTail]: a short one is the end of the list) keeps the tail, its
 * pages cost a request each; not so for a list made stale (no state row): something changed, maybe further down.
 */
internal suspend fun ListDao.putEntries(
    listKey: String,
    itemIds: List<String>,
    startPosition: Int,
    isRefresh: Boolean,
    canKeepTail: Boolean = false
) {
    val isNew = getItemIds(listKey, startPosition, startPosition + itemIds.size) != itemIds
    if (isNew) {
        insertEntries(
            itemIds.mapIndexed { index, itemId ->
                ListEntryEntity(listKey = listKey, position = startPosition + index, itemId = itemId)
            }
        )
    }
    if (isRefresh) {
        val isTailKept = !isNew && canKeepTail && getUpdatedAt(listKey) != null
        if (!isTailKept) deleteEntriesFrom(listKey = listKey, fromPosition = startPosition + itemIds.size)
    }
}