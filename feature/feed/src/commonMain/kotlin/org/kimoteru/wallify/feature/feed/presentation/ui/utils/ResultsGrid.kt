package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

@Immutable
internal data class ResultsPlace(
    val listRetries: Set<Long>,
    val gridState: LazyStaggeredGridState,
    val contentPadding: PaddingValues,
    val obtainEvent: (UiEvent) -> Unit
)

@Composable
internal fun <T : Any> ResultsGrid(
    paging: LazyPagingItems<T>,
    itemKey: (T) -> Any,
    emptyText: StringResource,
    mode: PhotoGridMode,
    place: ResultsPlace,
    isEdgeToEdge: Boolean = true,
    itemContent: @Composable (T) -> Unit
) {
    PagingPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = paging,
        itemKey = itemKey,
        emptyText = stringResource(emptyText),
        refreshRetries = place.listRetries,
        onRefreshError = { listKey, error, hasItems ->
            place.obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRefreshRetried = { listKey -> place.obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
        mode = mode,
        state = place.gridState,
        contentPadding = place.contentPadding,
        isEdgeToEdge = isEdgeToEdge,
        itemContent = itemContent
    )
}