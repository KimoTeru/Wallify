package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.CancellationException
import org.kimoteru.wallify.core.database.dao.ListDao
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity
import org.kimoteru.wallify.core.platform.time.TimeProvider
import org.koin.core.annotation.Singleton
import kotlin.time.Duration

/**
 * What the loading of saved data shares: the clock, the age check against a [CacheTtl] and the [ListDao] that keeps
 * the age of every list and item. The lists themselves are loaded by [ListRemoteMediator] (see [pager]); single
 * items and short lists by [refreshableFlow] and [refreshableListFlow]. They do the request, the decoding of the
 * answer and the mapping on `dispatchers.io` of the repository that calls them: the screens collect them on the main
 * thread, where a page decoded during a scroll drops frames.
 */
@Singleton
class CacheLoader(
    internal val listDao: ListDao,
    private val budget: RequestBudget,
    private val time: TimeProvider,
    /** Joins the writes of one page of a list. */
    internal val transaction: CacheTransaction
) {

    /** The moment an age is counted from. */
    fun now(): Long = time.nowEpochMillis()

    /** A list saved at [savedAtEpochMillis] is fresh while it is younger than [ttl]; a zero [ttl] is never fresh. */
    fun isFresh(savedAtEpochMillis: Long, ttl: Duration): Boolean {
        if (ttl <= Duration.ZERO) return false
        val age = now() - savedAtEpochMillis
        return age in 0 until ttl.inWholeMilliseconds
    }

    /** The list or item [key] is fresh while it was loaded less than [ttl] ago; a key never loaded is not fresh. */
    internal suspend fun isFresh(key: String, ttl: Duration): Boolean {
        val updatedAt = listDao.getUpdatedAt(key)
        return updatedAt != null && isFresh(updatedAt, ttl)
    }

    /**
     * Whether the opened list or item [key] is loaded now, taking a place of the [RequestBudget] if it is: ask once
     * per request and send it after `true`. A fresh one is not loaded. An old one, whose data is on screen
     * ([hasSaved]), is refreshed as [policy] says. Without saved data there is nothing to show, and a list without an
     * age was invalidated by a change of the user: both are always loaded.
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

    /** Remembers that the list or item [key] has just been loaded; a failing write only costs one request later. */
    internal suspend fun markLoaded(key: String) {
        saveQuietly { listDao.upsertState(ListStateEntity(listKey = key, updatedAtEpochMillis = now())) }
    }

    /** A failing write must not turn a good answer of the backend into an error. */
    internal suspend fun saveQuietly(block: suspend () -> Unit) = ignoringFailure(block)
}

/** What a saved but old item costs when it is opened. */
internal enum class LoadPolicy {
    /** Refreshed within the [RequestBudget]: the app does it by itself. */
    Background,

    /** Refreshed every time: it is what the requests are saved for, a photo the user has opened. */
    OpenedByUser,

    /** Not refreshed at all: the row a list has saved already holds everything the screen shows. */
    OnceOnly
}

/** Runs a write whose failure costs nothing but one more request later. */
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
 * Writes one loaded range of the list [listKey] from [startPosition]. After a refresh ([isRefresh]) the old tail of
 * the list is dropped, but the first rows are replaced in place, so the list on screen is never empty in between.
 * Rows that already hold the same ids are not written: any write invalidates every list on screen, and a list that
 * reloads loses its scroll position. A refresh that brings the same whole page ([canKeepTail]: a short one is the end
 * of the list) found nothing new, so the tail stays: its pages cost a request each. Not so for a list made stale (it
 * has no state row): something changed in it, maybe further than the first page.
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