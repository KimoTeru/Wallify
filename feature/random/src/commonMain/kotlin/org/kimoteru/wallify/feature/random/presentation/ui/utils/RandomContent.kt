package org.kimoteru.wallify.feature.random.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridShimmer
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState

/** What is under the bar: the placeholders of the first load, the failure without photos, or the set itself. */
@Composable
internal fun RandomContent(
    uiState: UiState,
    gridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val isEmpty = uiState.photos.isEmpty()
    val isFirstLoad = uiState.isLoading && isEmpty
    val hasOnlyError = uiState.error != null && isEmpty

    // A set of random photos is shown as a grid of equal cards whatever layout the feed uses.
    when {
        isFirstLoad -> PhotoGridShimmer(
            modifier = Modifier.fillMaxSize(),
            mode = PhotoGridMode.Grid,
            contentPadding = contentPadding
        )

        hasOnlyError -> ErrorContentLayout(
            error = uiState.error,
            onRetry = { obtainEvent(UiEvent.Shuffle) }
        )

        else -> RandomGrid(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            state = gridState,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        )
    }
}