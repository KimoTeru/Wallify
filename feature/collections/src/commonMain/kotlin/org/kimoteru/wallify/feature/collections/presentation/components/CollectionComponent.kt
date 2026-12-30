package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

/** What the screen of one collection asks of its logic. */
interface CollectionComponent : BaseComponent<UiState, UiEvent> {
    /** The photos of the collection. */
    val photos: Flow<PagingData<PhotoCardUi>>
}

/** Where the screen of a collection asks to go. */
sealed interface CollectionNavigationEvent : BaseNavigationEvent {
    /** The collection is gone: its screen leaves, wherever it lies in the stack. */
    data object Close : CollectionNavigationEvent

    /** The screen of a photo. */
    data class OpenPhoto(val photoId: String) : CollectionNavigationEvent

    /** The screen of a similar collection. */
    data class OpenCollection(val collectionId: String) : CollectionNavigationEvent

    /** The profile of the author. */
    data class OpenProfile(val username: String) : CollectionNavigationEvent
}