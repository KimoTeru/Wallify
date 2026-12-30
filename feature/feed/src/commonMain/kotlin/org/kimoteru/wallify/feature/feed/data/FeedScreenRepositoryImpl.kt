package org.kimoteru.wallify.feature.feed.data

import androidx.paging.PagingData
import androidx.paging.filter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.feature.feed.domain.FeedScreenRepository
import org.koin.core.annotation.Factory

/** Takes the lists of the feed screen from the shared repositories and chooses between the feed and the search. */
@Factory
internal class FeedScreenRepositoryImpl(
    private val photoRepository: PhotoRepository,
    private val searchRepository: SearchRepository,
    topicRepository: TopicRepository,
    collectionRepository: CollectionRepository,
    settingsRepository: UserSettingsRepository
) : FeedScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    // The same lists as on the tabs of the topics and the collections, so the database answers there after this.
    override val featuredTopics: Flow<PagingData<Topic>> = topicRepository
        .getTopicsFlow(order = TopicsOrder.Featured)
        .map { paging -> paging.filter { topic -> !topic.isIllustration } }

    override val showcaseCollections: Flow<PagingData<PhotoCollection>> = collectionRepository.getCollectionsFlow()

    override fun getPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>> =
        if (query.query.isBlank()) photoRepository.getPhotosFlow() else searchRepository.searchPhotosFlow(query)

    override fun getCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>> =
        if (query.isBlank()) flowOf(PagingData.empty()) else searchRepository.searchCollectionsFlow(query)

    override fun getUsersFlow(query: String): Flow<PagingData<User>> =
        if (query.isBlank()) flowOf(PagingData.empty()) else searchRepository.searchUsersFlow(query)
}