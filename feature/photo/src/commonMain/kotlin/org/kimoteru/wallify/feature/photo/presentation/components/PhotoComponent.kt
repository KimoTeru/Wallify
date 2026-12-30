package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

interface PhotoComponent : BaseComponent<UiState, UiEvent> {
    val collections: Flow<PagingData<PhotoCollection>>
}

sealed interface PhotoNavigationEvent : BaseNavigationEvent {
    data class OpenProfile(val username: String) : PhotoNavigationEvent

    data class OpenSearch(val query: String) : PhotoNavigationEvent

    data object OpenDownloads : PhotoNavigationEvent
}