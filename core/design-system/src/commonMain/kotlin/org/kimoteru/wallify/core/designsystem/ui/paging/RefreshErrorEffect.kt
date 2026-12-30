package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.currentCompositeKeyHashCode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseError

/**
 * The effect keeps no state of its own: the logic of the screen decides what is shown once (`code/presentation.md`
 * § Action failure). A new composition starts without items, so a `null` error with `hasItems = false` is not the end
 * of a failure. The key of a list is its place in the composition, the same after a rotation.
 */
@Composable
fun RefreshErrorEffect(
    paging: LazyPagingItems<*>,
    retryLists: Set<Long>,
    onChange: (listKey: Long, error: ResponseError?, hasItems: Boolean) -> Unit,
    onRetried: (listKey: Long) -> Unit
) {
    val listKey = currentCompositeKeyHashCode
    val hasItems = paging.itemCount > 0
    val failure = paging.refreshError?.takeIf { hasItems }
    val isRetry = listKey in retryLists
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnRetried by rememberUpdatedState(onRetried)

    LaunchedEffect(failure, hasItems) {
        currentOnChange(listKey, failure?.responseError, hasItems)
    }

    LaunchedEffect(isRetry) {
        if (isRetry) {
            paging.retry()
            currentOnRetried(listKey)
        }
    }
}