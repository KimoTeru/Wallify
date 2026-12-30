package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

/** The first photo of the editorial feed is the photo of the day: a photo of its own would cost one more request. */
private const val HERO_COUNT = 1

/**
 * One mosaic from edge to edge: the photo of the day, the topics, the colors and the collections of the photo service,
 * then the endless feed. The search floats over the photo.
 */
@Composable
internal fun FeedHome(
    uiState: UiState,
    component: FeedComponent,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val photos = component.photos.collectAsLazyPagingItems()
    val knownPhotos = rememberKnownItems(photos) { card -> card.id }
    val topics = component.topics.collectAsLazyPagingItems()
    val showcase = component.showcase.collectAsLazyPagingItems()
    val mode = LocalPhotoGridMode.current
    val emptyText = stringResource(Res.string.common_photos_empty)
    val onPhotoOfTheDaySettled = rememberOnPhotoOfTheDaySettled(photos)

    HeaderPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = photos,
        state = state,
        contentPadding = contentPadding,
        refreshRetries = uiState.listRetries,
        onRefreshError = { listKey, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRefreshRetried = { listKey -> obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
        mode = mode,
        isHeaderEdgeToEdge = true,
        header = {
            Showcase(
                photos = photos,
                knownPhotos = knownPhotos,
                tiles = ShowcaseTiles(topics = topics, collections = showcase, colors = uiState.colors),
                scrolledPx = { state.scrolledPx() },
                contentPadding = contentPadding,
                onPhotoOfTheDaySettled = onPhotoOfTheDaySettled,
                obtainEvent = obtainEvent
            )
        }
    ) {
        photoItems(knownPhotos, mode = mode, skip = HERO_COUNT, onOpen = { obtainEvent(UiEvent.OpenPhoto(it)) })
        statusItems(paging = photos, emptyText = emptyText, mode = mode, onRetry = { photos.retry() })
    }
}

/**
 * Holds the splash until the photo of the day is drawn: the first thing the user sees is the photo, not its color.
 * A failed one is not waited for. Returns what the photo calls once it is drawn.
 */
@Composable
private fun rememberOnPhotoOfTheDaySettled(photos: LazyPagingItems<*>): () -> Unit {
    var isSettled by remember { mutableStateOf(false) }
    ReportContentShown { isSettled || hasNoPhotoToWaitFor(photos) }

    return { isSettled = true }
}

/** Whether the feed has finished loading without a single photo. */
private fun hasNoPhotoToWaitFor(photos: LazyPagingItems<*>): Boolean = photos.itemCount == 0 && !photos.isRefreshing