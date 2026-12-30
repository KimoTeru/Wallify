package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.feature.feed.domain.FeedScreenRepository

/** Remembers what the logic of the feed asked for; every list is empty. */
internal class FakeFeedScreenRepository : FeedScreenRepository {
    val photoQueries = mutableListOf<SearchPhotosQuery>()
    val collectionQueries = mutableListOf<String>()
    val userQueries = mutableListOf<String>()

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    override val featuredTopics: Flow<PagingData<Topic>> = flowOf(PagingData.empty())

    override val showcaseCollections: Flow<PagingData<PhotoCollection>> = flowOf(PagingData.empty())

    override fun getPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>> {
        photoQueries += query
        return flowOf(PagingData.empty())
    }

    override fun getCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>> {
        collectionQueries += query
        return flowOf(PagingData.empty())
    }

    override fun getUsersFlow(query: String): Flow<PagingData<User>> {
        userQueries += query
        return flowOf(PagingData.empty())
    }
}