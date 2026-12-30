package org.kimoteru.wallify.core.presentation.paging

import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.model.photo.ImageQuality

/**
 * Ready cards of a paged list for the [quality] of the lists, built in the logic.
 *
 * The rows are cached, because one `PagingData` of a pager may be collected only once and every new quality collects it
 * again. The cards are cached too: a screen that is opened again (a photo over it was closed) takes them on its very
 * first frame only from a shared flow. After any other operator the first frame is empty, the
 * grid has nowhere to stand and returns to its top ([cachedForScreen]).
 */
fun <T : Any, R : Any> Flow<PagingData<T>>.cachedCards(
    scope: CoroutineScope,
    quality: Flow<ImageQuality>,
    toCard: (T, ImageQuality) -> R
): Flow<PagingData<R>> = cachedIn(scope)
    .combine(quality) { items, current -> items.map { item -> toCard(item, current) } }
    .cachedForScreen(scope)

/**
 * `cachedIn` for a list whose screen may be covered by another one. A list from the database is read anew after every
 * write to its tables, and an opened photo is such a write. Nobody loads the new list while its screen is away, so the
 * screen would come back to an empty one and to its top. Here the old list, with everything it has loaded, waits for
 * the screen, and the new one takes its place after that, in front of the user. Nothing is asked for before the first
 * show.
 */
fun <T : Any> Flow<PagingData<T>>.cachedForScreen(scope: CoroutineScope): Flow<PagingData<T>> {
    val shown = MutableSharedFlow<PagingData<T>>(replay = 1)

    scope.launch {
        shown.awaitScreen()
        cachedIn(scope).collectLatest { pagingData ->
            shown.awaitScreen()
            shown.emit(pagingData)
        }
    }

    return shown
}

/** Waits until a screen collects the flow. */
private suspend fun MutableSharedFlow<*>.awaitScreen() {
    subscriptionCount.first { count -> count > 0 }
}