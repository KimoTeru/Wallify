package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

@Immutable
internal data class ResultsPlace(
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
    val refreshError = paging.refreshError?.takeIf { paging.itemCount > 0 }
    LaunchedEffect(refreshError) {
        if (refreshError != null) {
            place.obtainEvent(UiEvent.RefreshFailed(refreshError.responseError, paging::retry))
        }
    }

    PagingPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = paging,
        itemKey = itemKey,
        emptyText = stringResource(emptyText),
        mode = mode,
        state = place.gridState,
        contentPadding = place.contentPadding,
        isEdgeToEdge = isEdgeToEdge,
        itemContent = itemContent
    )
}