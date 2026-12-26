package org.kimoteru.wallify.feature.random.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.photo.EnteringItem
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridLayout
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshIndicator
import org.kimoteru.wallify.core.presentation.photo.PhotoCard
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.emptyItem
import org.kimoteru.wallify.core.presentation.photo.mosaicHeaderPadding
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_content
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState

private const val FILTERS_KEY = "filters"

/**
 * The set as equal cards, whatever layout the feed uses, under its filters. Pulling it down is the same as the shuffle
 * button: a new set.
 */
@Composable
internal fun RandomGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val emptyText = stringResource(Res.string.common_photos_empty)

    PhotoGridLayout(
        modifier = modifier,
        mode = PhotoGridMode.Grid,
        state = state,
        contentPadding = contentPadding,
        refreshIndicator = rememberRefreshIndicator(
            isRefreshing = uiState.isLoading,
            onRefresh = { obtainEvent(UiEvent.Shuffle) }
        )
    ) {
        item(key = FILTERS_KEY, span = StaggeredGridItemSpan.FullLine) {
            PhotoFilterChips(
                modifier = Modifier
                    .fillMaxWidth()
                    .mosaicHeaderPadding(contentPadding),
                orientations = uiState.orientations,
                selectedOrientation = uiState.orientation,
                onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
            ) {
                GlassChip(
                    text = stringResource(Res.string.feed_filter_content),
                    selected = uiState.isStrictContent,
                    onClick = { obtainEvent(UiEvent.ToggleStrictContent) }
                )
            }
        }

        itemsIndexed(
            items = uiState.photos,
            key = { _, card -> card.id }
        ) { index, card ->
            EnteringItem(index = index) {
                PhotoCard(
                    card = card,
                    mode = PhotoGridMode.Grid,
                    onClick = { obtainEvent(UiEvent.OpenPhoto(card.id)) }
                )
            }
        }

        if (uiState.photos.isEmpty()) emptyItem(emptyText)
    }
}