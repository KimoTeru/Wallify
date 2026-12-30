package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState

interface CollectionsComponent : BaseComponent<UiState, UiEvent> {
    val collections: Flow<PagingData<CollectionCardUi>>
}

sealed interface CollectionsNavigationEvent : BaseNavigationEvent {
    data class OpenCollection(val collectionId: String) : CollectionsNavigationEvent
}