package org.kimoteru.wallify.core.data.repository

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.data.remote.TopicRemoteDataSource
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.topic
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers

@OptIn(ExperimentalCoroutinesApi::class)
class TopicRepositoryImplTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val cache = CacheTestEnvironment(dispatcher)
    private val remote = FakeTopicRemoteDataSource()
    private val repository = TopicRepositoryImpl(
        topicRemoteDataSource = remote,
        topicDao = cache.database.topicDao(),
        photoDao = cache.database.photoDao(),
        cacheLoader = cache.loader,
        cacheStore = cache.store,
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    @AfterTest
    fun closeDatabase() = cache.database.close()

    @Test
    fun topicsComeInTheOrderOfTheBackend() = runTest(dispatcher) {
        val topics = repository.getTopicsFlow(order = TopicsOrder.Featured).shownItems()

        assertEquals(SampleData.topics, topics)
    }

    @Test
    fun savedTopicOpensBySlugWithoutTheBackend() = runTest(dispatcher) {
        repository.getTopicsFlow().shownItems()
        remote.topic = Response.Error(ResponseError(message = "down", code = 500))

        val topic = repository.getTopicFlow("nature").filterIsInstance<Resource.Success<Topic>>().first().data

        assertEquals("Nature", topic.title)
    }

    @Test
    fun unknownTopicReportsTheFailure() = runTest(dispatcher) {
        remote.topic = Response.Error(ResponseError(message = "missing", code = 404))

        val answer = repository.getTopicFlow("missing").first { it !is Resource.Loading }

        assertEquals(404, assertIs<Resource.Error>(answer).error.code)
    }

    @Test
    fun photosOfAnotherFilterAreAskedForAndKeptApart() = runTest(dispatcher) {
        repository.getTopicPhotosFlow("nature").shownItems()
        remote.photos = listOf(photo("portrait"))

        val portraits = repository
            .getTopicPhotosFlow("nature", orientation = PhotoOrientation.Portrait)
            .shownItems()
        val all = repository.getTopicPhotosFlow("nature").shownItems()

        assertEquals(listOf("portrait"), portraits.map { it.id })
        assertEquals(listOf("a"), all.map { it.id })
        assertEquals(listOf(null, PhotoOrientation.Portrait), remote.orientations)
    }
}

private class FakeTopicRemoteDataSource : TopicRemoteDataSource {
    var topic: Response<Topic> = Response.Success(topic("nature"))
    var photos: List<Photo> = listOf(photo("a"))

    /** The orientation of every request for the photos, in order. */
    val orientations = mutableListOf<PhotoOrientation?>()

    override suspend fun getTopics(
        ids: List<String>,
        order: TopicsOrder?,
        page: Int,
        size: Int
    ): Response<List<Topic>> = Response.Success(if (page == 1) SampleData.topics else emptyList())

    override suspend fun getTopic(idOrSlug: String): Response<Topic> = topic

    override suspend fun getTopicPhotos(
        idOrSlug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?,
        page: Int,
        size: Int
    ): Response<List<Photo>> {
        if (page == 1) orientations += orientation
        return Response.Success(if (page == 1) photos else emptyList())
    }
}