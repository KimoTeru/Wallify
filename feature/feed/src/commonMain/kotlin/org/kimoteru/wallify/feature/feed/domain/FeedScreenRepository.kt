package org.kimoteru.wallify.feature.feed.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User

/** Data of the feed screen: the lists of the feed and of the search, and the quality of their pictures. */
interface FeedScreenRepository {

    /** The picture quality the user has chosen for lists. */
    val listImageQuality: Flow<ImageQuality>

    /** The topics shown as tiles over the feed, without the topics of drawings. */
    val featuredTopics: Flow<PagingData<Topic>>

    /** The collections of the photo service shown as tiles over the feed. */
    val showcaseCollections: Flow<PagingData<PhotoCollection>>

    /** The photos found by [query]; the editorial feed while its text is blank. */
    fun getPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>>

    /** The collections found by [query]; an empty list, without a request, while it is blank. */
    fun getCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>>

    /** The authors found by [query]; an empty list, without a request, while it is blank. */
    fun getUsersFlow(query: String): Flow<PagingData<User>>
}