package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

/** The first photo of the editorial feed is the photo of the day: a photo of its own would cost one more request. */
private const val HERO_COUNT = 1

@Composable
internal fun FeedHome(
    uiState: UiState,
    photos: LazyPagingItems<PhotoCardUi>,
    topics: LazyPagingItems<TopicCardUi>,
    showcase: LazyPagingItems<CollectionCardUi>,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val knownPhotos = rememberKnownItems(photos) { card -> card.id }
    val mode = LocalPhotoGridMode.current
    val emptyText = stringResource(Res.string.common_photos_empty)
    val onPhotoOfTheDaySettled = rememberOnPhotoOfTheDaySettled(photos)

    val refreshError = photos.refreshError?.takeIf { photos.itemCount > 0 }

    LaunchedEffect(refreshError, obtainEvent) {
        if (refreshError != null) {
            obtainEvent(UiEvent.RefreshFailed(refreshError.responseError, photos::retry))
        }
    }

    HeaderPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = photos,
        state = state,
        contentPadding = contentPadding,
        mode = mode,
        isHeaderEdgeToEdge = true,
        header = {
            Showcase(
                photos = photos,
                knownPhotos = knownPhotos,
                tiles = ShowcaseTiles(
                    topics = topics,
                    isTopicsExpanded = uiState.isTopicsExpanded,
                    collections = showcase,
                    colors = uiState.colors
                ),
                scrolledPx = { state.scrolledPx() },
                contentPadding = contentPadding,
                onPhotoOfTheDaySettled = onPhotoOfTheDaySettled,
                obtainEvent = obtainEvent
            )
        }
    ) {
        photoItems(
            photos = knownPhotos,
            mode = mode,
            skip = HERO_COUNT,
            onOpen = { card -> obtainEvent(UiEvent.OpenPhoto(card)) }
        )
        statusItems(paging = photos, emptyText = emptyText, mode = mode, onRetry = { photos.retry() })
    }
}

/** The start of the app is measured up to the photo of the day; a failed one is not waited for. */
@Composable
private fun rememberOnPhotoOfTheDaySettled(photos: LazyPagingItems<*>): () -> Unit {
    var isSettled by remember { mutableStateOf(false) }
    val hasNoPhoto by remember(photos) { derivedStateOf { photos.itemCount == 0 && !photos.isRefreshing } }

    ReportContentShown(isShown = isSettled || hasNoPhoto)

    return { isSettled = true }
}