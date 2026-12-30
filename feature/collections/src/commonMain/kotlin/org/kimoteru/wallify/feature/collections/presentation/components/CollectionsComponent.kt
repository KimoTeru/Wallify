package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState

/** What the screen of the collections asks of its logic. */
interface CollectionsComponent : BaseComponent<UiState, UiEvent> {
    /** The collections of the photo service. */
    val collections: Flow<PagingData<CollectionCardUi>>
}

/** Where the screen of the collections asks to go. */
sealed interface CollectionsNavigationEvent : BaseNavigationEvent {
    /** The screen of a collection. */
    data class OpenCollection(val collectionId: String) : CollectionsNavigationEvent
}