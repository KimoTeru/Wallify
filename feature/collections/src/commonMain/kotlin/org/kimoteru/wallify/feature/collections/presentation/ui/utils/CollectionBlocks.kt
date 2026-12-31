package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.emptyItem
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.placeholderItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_related_empty
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

@Composable
internal fun CollectionGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    photos: Flow<PagingData<PhotoCardUi>>,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val photoPaging = if (uiState.selectedTab == Tab.Photos) photos.collectAsLazyPagingItems() else null
    val knownPhotos = photoPaging?.let { paging -> rememberKnownItems(paging) { card -> card.id } }
    val photosEmptyText = stringResource(Res.string.common_photos_empty)
    val relatedEmptyText = stringResource(Res.string.collection_related_empty)

    val refreshError = photoPaging?.takeIf { paging -> paging.itemCount > 0 }?.refreshError
    LaunchedEffect(refreshError, obtainEvent) {
        if (photoPaging != null && refreshError != null) {
            obtainEvent(UiEvent.RefreshFailed(refreshError.responseError, photoPaging::retry))
        }
    }

    HeaderPhotoGrid(
        modifier = modifier,
        paging = photoPaging,
        state = state,
        contentPadding = contentPadding,
        onRefresh = { photoPaging?.refresh() ?: obtainEvent(UiEvent.RetryRelated) },
        header = { CollectionHeader(uiState = uiState, obtainEvent = obtainEvent) }
    ) {
        if (photoPaging != null && knownPhotos != null) {
            photoItems(photos = knownPhotos, onOpen = { card -> obtainEvent(UiEvent.OpenPhoto(card)) })
            statusItems(
                paging = photoPaging,
                emptyText = photosEmptyText,
                onRetry = { photoPaging.retry() }
            )
        } else {
            relatedItems(uiState = uiState, emptyText = relatedEmptyText, obtainEvent = obtainEvent)
        }
    }
}

private fun LazyStaggeredGridScope.relatedItems(
    uiState: UiState,
    emptyText: String,
    obtainEvent: (UiEvent) -> Unit
) {
    when {
        uiState.related.isNotEmpty() -> items(
            items = uiState.related,
            key = { card -> card.id }
        ) { card ->
            CollectionCard(
                card = card,
                onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
            )
        }

        uiState.relatedError != null -> item(span = StaggeredGridItemSpan.FullLine) {
            ErrorContentLayout(
                error = uiState.relatedError,
                onRetry = { obtainEvent(UiEvent.RetryRelated) }
            )
        }

        uiState.isRelatedLoading -> placeholderItems()

        else -> emptyItem(emptyText)
    }
}