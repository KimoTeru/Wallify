package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

interface FeedComponent : BaseComponent<UiState, UiEvent> {
    val canNavigateBack: Boolean

    val photos: Flow<PagingData<PhotoCardUi>>

    val collections: Flow<PagingData<CollectionCardUi>>

    val users: Flow<PagingData<UserCardUi>>

    val topics: Flow<PagingData<TopicCardUi>>

    val showcase: Flow<PagingData<CollectionCardUi>>
}

sealed interface FeedNavigationEvent : BaseNavigationEvent {
    data class OpenPhoto(val card: PhotoCardUi) : FeedNavigationEvent
    data class OpenTopic(val slug: String) : FeedNavigationEvent
    data class OpenCollection(val collectionId: String) : FeedNavigationEvent
    data object OpenCollections : FeedNavigationEvent
    data class OpenProfile(val username: String) : FeedNavigationEvent
}