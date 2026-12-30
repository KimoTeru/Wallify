package org.kimoteru.wallify.core.data.cache

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.common.response.Response

/**
 * Paged list that the screen reads from Room: [rows] reads the saved rows ([E]) in the order of the list
 * [CacheEntry.key], [ListRemoteMediator] fills them from [fetch], and the layers above get them as [T].
 * Collect it in the presentation layer with `cachedIn(scope)`. The mediator loads, decodes and saves the pages on
 * `dispatchers.io` of the repository, not on the main thread that collects the list.
 *
 * Paging calls the mediator for the next page whenever a load of the source returns `nextKey = null`
 * (`PageFetcherSnapshot`, not `prefetchDistance`), and Room does so right after the first page is saved, so a refresh
 * would cost two requests. [OpenEndPagingSource] hides that end until the list is saved to its last page, and
 * `prefetchDistance` is only a few items: a wide window shows most of a page at once, and with a larger distance the
 * second page would be asked for without any scroll.
 *
 * Placeholders are on: Room invalidates the source on any write to its tables, and the reloaded source starts at the
 * refresh key `anchorPosition - initialLoadSize / 2`, which is an offset in the table. Without placeholders the
 * anchor is counted from the first loaded item, not from the table, so every second reload would start at the wrong
 * offset and the list would jump. With them the indexes of the list are the offsets, and the scroll position stays.
 */
@OptIn(ExperimentalPagingApi::class)
internal fun <E : Any, T : Any> BackendCache.pager(
    entry: CacheEntry,
    rows: ListRows<E, T>,
    fetch: suspend (page: Int, size: Int) -> Response<List<T>>
): Flow<PagingData<T>> = Pager(
    config = pagingConfig,
    remoteMediator = ListRemoteMediator<E, T>(
        entry = entry,
        loader = loader,
        dispatchers = dispatchers,
        source = PageSource(fetch = fetch, itemId = rows.itemId, save = rows.save)
    ),
    pagingSourceFactory = { openEndSource(entry.key, rows) }
).flow.map { data -> data.map(rows.toDomain) }

/** The saved rows of the list [listKey], with their end hidden while the backend has more pages. */
private fun <E : Any, T : Any> BackendCache.openEndSource(listKey: String, rows: ListRows<E, T>): PagingSource<Int, E> =
    OpenEndPagingSource(
        source = rows.pagingSource(listKey),
        savedIds = { loader.listDao.getItemIds(listKey, fromPosition = 0, toPosition = Int.MAX_VALUE) },
        isEnded = { loader.listDao.isEnded(listKey) == true }
    )

/** The next page is asked for this many items before the end of the saved ones. */
private const val PREFETCH_DISTANCE = 3

/** Pages of the size of the backend's, with placeholders (see [pager]). */
private val pagingConfig = PagingConfig(
    pageSize = DEFAULT_PAGE_SIZE,
    prefetchDistance = PREFETCH_DISTANCE,
    initialLoadSize = DEFAULT_PAGE_SIZE,
    enablePlaceholders = true
)