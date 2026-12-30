package org.kimoteru.wallify.core.data.cache

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.paging.FIRST_PAGE
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.database.entity.ListStateEntity

/**
 * - An old list is refreshed by itself only while the [RequestBudget] of the hour lasts; a refresh of the user
 *   (`LazyPagingItems.refresh()`) always runs.
 * - A refresh replaces the head of the saved list, so the list on screen stays until the new data lands, and stays at
 *   all if the backend fails.
 * - The next page is derived from how many rows are saved, so it works after a restart too. Paging asks for it only
 *   near the end ([OpenEndPagingSource]), so a refresh costs one request.
 * - A request of a source that has not seen all saved rows (it read the table before the last write: Paging queues the
 *   APPEND of an empty source while the REFRESH still runs, or of a source reloaded between two writes of a page) is
 *   answered without a request: a newer source reads those rows and asks again if the user reaches its end.
 * - The first page shorter than requested (possibly an empty one) is saved as the end of the list
 *   (`ListStateEntity.isEnded`), so a list saved to its end asks for nothing more.
 */
@OptIn(ExperimentalPagingApi::class)
internal class ListRemoteMediator<E : Any, T : Any>(
    private val entry: CacheEntry,
    private val loader: CacheLoader,
    private val dispatchers: AppDispatchers,
    private val source: PageSource<T>
) : RemoteMediator<Int, E>() {

    private val listDao = loader.listDao

    private val listKey = entry.key

    override suspend fun initialize(): InitializeAction {
        val hasSaved = listDao.countEntries(listKey) > 0
        val isDue = loader.tryTakeLoad(listKey, entry.ttl, hasSaved, entry.policy)
        return if (isDue) InitializeAction.LAUNCH_INITIAL_REFRESH else InitializeAction.SKIP_INITIAL_REFRESH
    }

    // Paging runs the mediator in the scope that collects the list (`cachedIn` on the main thread of the screen);
    // the request, the decoding of the page and its saving go to `io`, or every page loaded during a scroll drops
    // frames.
    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, E>
    ): MediatorResult = withContext(dispatchers.io) {
        loadPage(loadType, state)
    }

    private suspend fun loadPage(loadType: LoadType, state: PagingState<Int, E>): MediatorResult = try {
        when (loadType) {
            LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)
            LoadType.REFRESH -> fetchPage(FIRST_PAGE, state.config.pageSize, isRefresh = true)
            LoadType.APPEND -> append(state)
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        MediatorResult.Error(error)
    }

    private suspend fun append(state: PagingState<Int, E>): MediatorResult {
        // Items, not rows: the source shows a repeated item once, so it would never have seen all the rows.
        val isSourceBehind = listDao.countItems(listKey) > state.loadedCount()

        return if (isSourceBehind) {
            MediatorResult.Success(endOfPaginationReached = false)
        } else {
            appendNext(state.config.pageSize)
        }
    }

    private suspend fun appendNext(pageSize: Int): MediatorResult {
        val page = nextPage(pageSize)

        return if (page == null) {
            MediatorResult.Success(endOfPaginationReached = true)
        } else {
            fetchPage(page, pageSize, isRefresh = false)
        }
    }

    private suspend fun fetchPage(page: Int, pageSize: Int, isRefresh: Boolean): MediatorResult {
        return when (val response = source.fetch(page, pageSize)) {
            is Response.Error -> MediatorResult.Error(ResponseException(response.errorData))

            is Response.Success -> {
                val isEnded = response.data.size < pageSize
                savePage(response.data, startPosition = (page - FIRST_PAGE) * pageSize, isRefresh, isEnded)
                MediatorResult.Success(endOfPaginationReached = isEnded)
            }
        }
    }

    /** One transaction, so a list on screen reloads once, and a failed write leaves no half of a page. */
    private suspend fun savePage(
        items: List<T>,
        startPosition: Int,
        isRefresh: Boolean,
        isEnded: Boolean
    ) = loader.transaction.run {
        source.save(items)
        listDao.putEntries(
            listKey = listKey,
            itemIds = items.map(source.itemId),
            startPosition = startPosition,
            isRefresh = isRefresh,
            canKeepTail = !isEnded
        )
        // After the rows: putEntries reads the old state to see whether the list was made stale.
        if (isRefresh) {
            listDao.upsertState(ListStateEntity(listKey, updatedAtEpochMillis = loader.now(), isEnded = isEnded))
        } else if (isEnded) {
            listDao.setEnded(listKey, isEnded = true)
        }
    }

    /**
     * Rows the source that sent the request has seen: `itemsBefore` of its first page (the offset of the page; the
     * pager has placeholders on, so Room fills it; undefined counts as 0) plus the items of its pages.
     */
    private fun PagingState<Int, E>.loadedCount(): Int {
        val before = pages.firstOrNull()?.itemsBefore?.takeIf { it != PagingSource.LoadResult.Page.COUNT_UNDEFINED }
        return (before ?: 0) + pages.sumOf { it.data.size }
    }

    /**
     * `null` when the saved list has reached its end: the flag of `list_state` (which also covers a list that ends
     * exactly on a page border and an empty one), or a count that is not a whole number of pages. Read from the
     * database, so the last page is not asked for again by a new pager (another opening of the screen).
     */
    private suspend fun nextPage(pageSize: Int): Int? {
        val savedCount = listDao.countEntries(listKey)
        val isComplete = listDao.isEnded(listKey) == true || savedCount % pageSize != 0

        return if (isComplete) null else savedCount / pageSize + FIRST_PAGE
    }
}

internal class PageSource<T : Any>(
    val fetch: suspend (page: Int, size: Int) -> Response<List<T>>,
    val itemId: (T) -> String,
    /** Writes the elements only; their order is written by the mediator. */
    val save: suspend (items: List<T>) -> Unit
)