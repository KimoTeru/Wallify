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

/** What the screen of the feed and of the search asks of its logic. */
interface FeedComponent : BaseComponent<UiState, UiEvent> {
    /** Whether the screen was opened over another one (a search by a tag) and so has a back button. */
    val canNavigateBack: Boolean

    /** The photos of the feed, or the found ones while searching. */
    val photos: Flow<PagingData<PhotoCardUi>>

    /** The found collections. */
    val collections: Flow<PagingData<CollectionCardUi>>

    /** The found authors. */
    val users: Flow<PagingData<UserCardUi>>

    /** The tiles of the topics over the feed. */
    val topics: Flow<PagingData<TopicCardUi>>

    /** The tiles of the collections of the photo service over the feed. */
    val showcase: Flow<PagingData<CollectionCardUi>>
}

/** Where the feed asks to go. */
sealed interface FeedNavigationEvent : BaseNavigationEvent {
    /** The screen of a photo. */
    data class OpenPhoto(val photoId: String) : FeedNavigationEvent

    /** The screen of a topic. */
    data class OpenTopic(val slug: String) : FeedNavigationEvent

    /** The screen of a collection. */
    data class OpenCollection(val collectionId: String) : FeedNavigationEvent

    /** The profile of an author. */
    data class OpenProfile(val username: String) : FeedNavigationEvent
}