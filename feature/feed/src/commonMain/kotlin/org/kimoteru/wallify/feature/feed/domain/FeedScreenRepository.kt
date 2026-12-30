package org.kimoteru.wallify.feature.feed.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User

interface FeedScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    /** Without the topics of drawings. */
    val featuredTopics: Flow<PagingData<Topic>>

    val showcaseCollections: Flow<PagingData<PhotoCollection>>

    /** The editorial feed while the text of [query] is blank. */
    fun getPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>>

    /** An empty list, without a request, while [query] is blank. */
    fun getCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>>

    /** An empty list, without a request, while [query] is blank. */
    fun getUsersFlow(query: String): Flow<PagingData<User>>
}