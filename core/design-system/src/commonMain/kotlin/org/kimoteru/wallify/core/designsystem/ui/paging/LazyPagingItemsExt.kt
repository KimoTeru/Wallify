package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems

/**
 * Stable key for the item at [index]: the item's own id when it is loaded, otherwise a key of the placeholder. The
 * plain index would meet an equal number that is the id of a loaded item, and a lazy list fails on equal keys.
 */
inline fun <T : Any> LazyPagingItems<T>.keyAt(index: Int, crossinline id: (T) -> Any): Any =
    peek(index)?.let(id) ?: "placeholder:$index"

/** [index] kept inside the list, its end included. */
fun LazyPagingItems<*>.clampIndex(index: Int): Int = index.coerceIn(0, itemCount)

/**
 * First page is loading (initial load or pull to refresh). With a saved list that is still fresh the backend is not
 * asked, and `refresh` is over from the start, before the list is read from the database: without items the source is
 * looked at too, or the screen would be empty for a moment.
 */
val LazyPagingItems<*>.isRefreshing: Boolean
    get() = loadState.refresh is LoadState.Loading ||
        (itemCount == 0 && loadState.source.refresh is LoadState.Loading)

/** The next page is loading, show a footer loader. */
val LazyPagingItems<*>.isAppending: Boolean
    get() = loadState.append is LoadState.Loading

/** Failure of the first page load, or null. */
val LazyPagingItems<*>.refreshError: Throwable?
    get() = (loadState.refresh as? LoadState.Error)?.error

/** Failure of the next page load, or null. Call `retry()` to try again. */
val LazyPagingItems<*>.appendError: Throwable?
    get() = (loadState.append as? LoadState.Error)?.error

/** Loading finished successfully and there is nothing to show. */
val LazyPagingItems<*>.isEmpty: Boolean
    get() = itemCount == 0 &&
        !isRefreshing &&
        loadState.refresh is LoadState.NotLoading &&
        loadState.append.endOfPaginationReached