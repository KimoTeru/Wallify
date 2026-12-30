package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

class FeedDefaultComponent(
    componentContext: ComponentContext,
    initialQuery: String = String.Empty,
    navigateBack: (() -> Unit)? = null,
    private val openPhoto: (photoId: String) -> Unit,
    private val openCollection: (collectionId: String) -> Unit,
    private val openProfile: (username: String) -> Unit,
    /** The tiles of the topics are only in the feed itself; the search opened over another screen has none. */
    private val openTopic: (slug: String) -> Unit = {}
) : BaseDefaultComponent<FeedLogic, UiState, UiEvent, FeedNavigationEvent>(
    componentContext = componentContext,
    navigateBack = navigateBack
),
    FeedComponent {

    override val logic: FeedLogic = retainedLogic { get<FeedLogic> { parametersOf(initialQuery) } }

    override val canNavigateBack: Boolean = navigateBack != null

    override val photos: Flow<PagingData<PhotoCardUi>> = logic.photos

    override val collections: Flow<PagingData<CollectionCardUi>> = logic.collections

    override val users: Flow<PagingData<UserCardUi>> = logic.users

    override val topics: Flow<PagingData<TopicCardUi>> = logic.topics

    override val showcase: Flow<PagingData<CollectionCardUi>> = logic.showcase

    override fun obtainNavigateEvent(event: FeedNavigationEvent) {
        when (event) {
            is FeedNavigationEvent.OpenPhoto -> openPhoto(event.photoId)
            is FeedNavigationEvent.OpenCollection -> openCollection(event.collectionId)
            is FeedNavigationEvent.OpenProfile -> openProfile(event.username)
            is FeedNavigationEvent.OpenTopic -> openTopic(event.slug)
        }
    }
}