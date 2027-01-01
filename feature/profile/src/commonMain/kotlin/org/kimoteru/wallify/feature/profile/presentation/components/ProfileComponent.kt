package org.kimoteru.wallify.feature.profile.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

interface ProfileComponent : BaseComponent<UiState, UiEvent> {
    val canNavigateBack: Boolean

    val photos: Flow<PagingData<PhotoCardUi>>

    val collections: Flow<PagingData<CollectionCardUi>>
}

sealed interface ProfileNavigationEvent : BaseNavigationEvent {
    data class OpenPhoto(val card: PhotoCardUi) : ProfileNavigationEvent

    data class OpenCollection(val collectionId: String) : ProfileNavigationEvent
}