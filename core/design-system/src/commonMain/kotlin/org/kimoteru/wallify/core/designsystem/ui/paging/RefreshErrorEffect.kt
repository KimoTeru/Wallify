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
 * Reports a failed refresh of a list that already shows items (the saved list stays on screen) to [onChange] and
 * repeats the list when its key is in [retryLists] (the presses of "Try again" from the state of the screen,
 * `code/presentation.md` § Action failure). The effect keeps no state of its own: the screen answers the repeat with
 * [onRetried], and its logic decides what is shown once. [onChange] gets the key of the list, its failure (`null`
 * when there is none) and whether the list has items: a new composition starts without items, and its `null` is not
 * the end of a failure. The key of the list is its place in the composition, the same after a rotation. A list
 * without items shows its failure in place instead (`ErrorContentLayout`).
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