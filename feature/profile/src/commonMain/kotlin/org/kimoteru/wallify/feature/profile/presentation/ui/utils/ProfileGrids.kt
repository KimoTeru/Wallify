package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.collectionItems
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

/** Only what the header draws of the photo. */
private val BackdropSaver = listSaver<PhotoCardUi?, Any?>(
    save = { card -> card?.run { listOf(id, imageUrl, lowImageUrl, colorArgb) }.orEmpty() },
    restore = { saved ->
        saved.takeIf { it.isNotEmpty() }?.let { (id, imageUrl, lowImageUrl, colorArgb) ->
            PhotoCardUi(
                id = id as String,
                imageUrl = imageUrl as String,
                lowImageUrl = lowImageUrl as String,
                aspectRatio = null,
                colorArgb = colorArgb as Long?
            )
        }
    }
)

/**
 * The header stays the same item when the tab changes, so the segmented control slides instead of being created again
 * on the selected tab.
 */
@Composable
internal fun ProfileGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    photos: Flow<PagingData<PhotoCardUi>>,
    collections: Flow<PagingData<CollectionCardUi>>,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val photoPaging = if (uiState.selectedTab == Tab.Photos) photos.collectAsLazyPagingItems() else null
    val collectionPaging = if (photoPaging == null) collections.collectAsLazyPagingItems() else null
    val emptyText = stringResource(
        if (collectionPaging != null) Res.string.profile_collections_empty else Res.string.common_photos_empty
    )

    // The photos, the same photos filtered and the collections are different lists in one grid: each opens at the top.
    val gridState = rememberPhotoGridState(uiState.selectedTab, uiState.orientation, uiState.order)

    // The first photo that came stays over the profile, whatever tab or filter is chosen after it. It is saved: the
    // profile left on its collections comes back without the photos.
    var backdrop by rememberSaveable(stateSaver = BackdropSaver) { mutableStateOf<PhotoCardUi?>(null) }
    val firstPhoto = photoPaging?.itemSnapshotList?.firstOrNull()
    LaunchedEffect(firstPhoto) {
        if (backdrop == null) backdrop = firstPhoto
    }

    val knownPhotos = photoPaging?.let { paging -> rememberKnownItems(paging) { card -> card.id } }
    val knownCollections = collectionPaging?.let { paging -> rememberKnownItems(paging) { card -> card.id } }

    val paging = photoPaging ?: collectionPaging
    val refreshError = paging?.takeIf { it.itemCount > 0 }?.refreshError
    LaunchedEffect(refreshError, obtainEvent) {
        if (paging != null && refreshError != null) {
            obtainEvent(UiEvent.RefreshFailed(refreshError.responseError, paging::retry))
        }
    }

    HeaderPhotoGrid(
        modifier = modifier,
        paging = paging,
        state = gridState,
        contentPadding = contentPadding,
        isHeaderEdgeToEdge = true,
        header = {
            ProfileHeader(
                uiState = uiState,
                backdrop = backdrop,
                obtainEvent = obtainEvent
            )
        }
    ) {
        knownPhotos?.let { photos ->
            photoItems(photos = photos, onOpen = { card -> obtainEvent(UiEvent.OpenPhoto(card)) })
        }
        knownCollections?.let { collections ->
            collectionItems(collections = collections, onOpen = { id -> obtainEvent(UiEvent.OpenCollection(id)) })
        }
        if (paging != null) statusItems(paging = paging, emptyText = emptyText)
    }
}