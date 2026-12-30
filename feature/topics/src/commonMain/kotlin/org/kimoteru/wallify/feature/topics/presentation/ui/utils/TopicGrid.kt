package org.kimoteru.wallify.feature.topics.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState

/** The photos of the chosen topic as equal cards, whatever layout the feed uses, under its description and filters. */
@Composable
internal fun TopicGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    description: String?,
    photos: LazyPagingItems<PhotoCardUi>,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val knownPhotos = rememberKnownItems(photos) { card -> card.id }
    val emptyText = stringResource(Res.string.common_photos_empty)

    HeaderPhotoGrid(
        modifier = modifier,
        paging = photos,
        state = state,
        contentPadding = contentPadding,
        refreshRetries = uiState.listRetries,
        onRefreshError = { listKey, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRefreshRetried = { listKey -> obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
        header = {
            TopicHeader(
                uiState = uiState,
                description = description,
                obtainEvent = obtainEvent
            )
        }
    ) {
        photoItems(photos = knownPhotos, onOpen = { id -> obtainEvent(UiEvent.OpenPhoto(id)) })
        statusItems(
            paging = photos,
            emptyText = emptyText,
            onRetry = { photos.retry() }
        )
    }
}

/** What scrolls above the photos: the description of the topic and the chips of orientation and order. */
@Composable
private fun TopicHeader(
    uiState: UiState,
    description: String?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        description?.let { text ->
            Text(
                modifier = Modifier.widthIn(max = appSize.panel.contentMaxWidth),
                text = text,
                style = appTypography.h6.regular,
                color = appColor.text.common
            )
        }

        PhotoFilterChips(
            orientations = uiState.orientations,
            selectedOrientation = uiState.orientation,
            onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
        ) {
            uiState.orders.forEach { order ->
                GlassChip(
                    text = stringResource(order.label),
                    selected = order.toDomain() == uiState.order,
                    onClick = { obtainEvent(UiEvent.SelectOrder(order.toDomain())) }
                )
            }
        }
    }
}