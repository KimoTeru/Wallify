package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems

/** A plain index as the placeholder key could equal the id of a loaded item, and a lazy list fails on equal keys. */
inline fun <T : Any> LazyPagingItems<T>.keyAt(index: Int, crossinline id: (T) -> Any): Any =
    peek(index)?.let(id) ?: "placeholder:$index"

fun LazyPagingItems<*>.clampIndex(index: Int): Int = index.coerceIn(0, itemCount)

/**
 * With a saved list that is still fresh, `refresh` is over before the list is read from the database: without items the
 * source is looked at too, or the screen would be empty for a moment.
 */
val LazyPagingItems<*>.isRefreshing: Boolean
    get() = loadState.refresh is LoadState.Loading ||
        (itemCount == 0 && loadState.source.refresh is LoadState.Loading)

val LazyPagingItems<*>.isAppending: Boolean
    get() = loadState.append is LoadState.Loading

val LazyPagingItems<*>.refreshError: Throwable?
    get() = (loadState.refresh as? LoadState.Error)?.error

val LazyPagingItems<*>.appendError: Throwable?
    get() = (loadState.append as? LoadState.Error)?.error

val LazyPagingItems<*>.isEmpty: Boolean
    get() = itemCount == 0 &&
        !isRefreshing &&
        loadState.refresh is LoadState.NotLoading &&
        loadState.append.endOfPaginationReached