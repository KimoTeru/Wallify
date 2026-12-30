package org.kimoteru.wallify.core.testing.fake

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.asResource
import org.kimoteru.wallify.core.testing.data.pagingOf
import org.kimoteru.wallify.core.testing.data.with

/** Topics in memory that record what a screen asks for. */
class FakeTopicRepository(
    private val topics: List<Topic> = SampleData.topics,
    private val photos: List<Photo> = SampleData.photos
) : TopicRepository {
    /** Orders the list of topics was asked for, in order. */
    val topicOrders = mutableListOf<TopicsOrder?>()

    /** Slugs whose photos were asked for, in order. */
    val photoRequests = mutableListOf<String>()

    /** Orientation and order of each of [photoRequests]. */
    val photoFilters = mutableListOf<Pair<PhotoOrientation?, PhotosOrder?>>()

    override fun getTopicsFlow(ids: List<String>, order: TopicsOrder?): Flow<PagingData<Topic>> {
        topicOrders += order
        return flowOf(pagingOf(topics.filter { ids.isEmpty() || it.id in ids || it.slug in ids }))
    }

    override fun getTopicFlow(idOrSlug: String): Flow<Resource<Topic>> =
        flowOf(topics.find { it.id == idOrSlug || it.slug == idOrSlug }.asResource())

    override fun getTopicPhotosFlow(
        idOrSlug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Flow<PagingData<Photo>> {
        photoRequests += idOrSlug
        photoFilters += orientation to order
        return flowOf(pagingOf(photos.with(orientation)))
    }
}

/** Finds by the text of the sample data, whatever its case. */
class FakeSearchRepository(
    private val photos: List<Photo> = SampleData.photos,
    private val collections: List<PhotoCollection> = SampleData.collections,
    private val users: List<User> = SampleData.users
) : SearchRepository {
    /** Searches for photos, in order. */
    val queries = mutableListOf<SearchPhotosQuery>()

    /** Texts collections were searched by, in order. */
    val collectionQueries = mutableListOf<String>()

    /** Texts users were searched by, in order. */
    val userQueries = mutableListOf<String>()

    override fun searchPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>> {
        queries += query
        val found = photos.filter { photo ->
            (photo.tags + photo.description).any { text -> text.orEmpty().contains(query.query, ignoreCase = true) }
        }
        return flowOf(pagingOf(found.with(query.orientation)))
    }

    override fun searchCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>> {
        collectionQueries += query
        return flowOf(pagingOf(collections.filter { it.title.contains(query, ignoreCase = true) }))
    }

    override fun searchUsersFlow(query: String): Flow<PagingData<User>> {
        userQueries += query
        return flowOf(pagingOf(users.filter { it.name.contains(query, ignoreCase = true) }))
    }
}