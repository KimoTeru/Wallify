package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

interface CollectionComponent : BaseComponent<UiState, UiEvent> {
    val photos: Flow<PagingData<PhotoCardUi>>
}

sealed interface CollectionNavigationEvent : BaseNavigationEvent {
    /** The collection is gone: its screen leaves, wherever it lies in the stack. */
    data object Close : CollectionNavigationEvent

    data class OpenPhoto(val card: PhotoCardUi) : CollectionNavigationEvent

    data class OpenCollection(val collectionId: String) : CollectionNavigationEvent

    data class OpenProfile(val username: String) : CollectionNavigationEvent
}