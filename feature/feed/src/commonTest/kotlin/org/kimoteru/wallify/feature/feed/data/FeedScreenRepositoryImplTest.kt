package org.kimoteru.wallify.feature.feed.data

import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeSearchRepository
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class FeedScreenRepositoryImplTest {

    private val photoRepository = FakePhotoRepository()
    private val searchRepository = FakeSearchRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val repository = FeedScreenRepositoryImpl(
        photoRepository = photoRepository,
        searchRepository = searchRepository,
        topicRepository = FakeTopicRepository(),
        collectionRepository = FakeCollectionRepository(),
        settingsRepository = settingsRepository
    )

    @Test
    fun blankTextGivesTheFeed() {
        repository.getPhotosFlow(SearchPhotosQuery(query = " "))

        assertEquals(1, photoRepository.feedRequests)
        assertTrue(searchRepository.queries.isEmpty())
    }

    @Test
    fun textSearchesPhotos() {
        repository.getPhotosFlow(SearchPhotosQuery(query = "sea"))

        assertEquals(0, photoRepository.feedRequests)
        assertEquals(listOf(SearchPhotosQuery(query = "sea")), searchRepository.queries)
    }

    @Test
    fun blankTextAsksForNoCollectionsNorAuthors() {
        repository.getCollectionsFlow(" ")
        repository.getUsersFlow("")

        assertTrue(searchRepository.collectionQueries.isEmpty())
        assertTrue(searchRepository.userQueries.isEmpty())
    }

    @Test
    fun textSearchesCollectionsAndAuthors() {
        repository.getCollectionsFlow("lake")
        repository.getUsersFlow("jane")

        assertEquals(listOf("lake"), searchRepository.collectionQueries)
        assertEquals(listOf("jane"), searchRepository.userQueries)
    }

    @Test
    fun topicsOfDrawingsAreLeftOut() = runTest(UnconfinedTestDispatcher()) {
        val topics = itemsOf(repository.featuredTopics.first())

        assertTrue(topics.isNotEmpty())
        assertTrue(topics.none { topic -> topic.isIllustration })
    }

    @Test
    fun qualityOfTheListsFollowsTheSettings() = runTest {
        settingsRepository.settings.value = UserSettings(listImageQuality = ImageQuality.Low)

        assertEquals(ImageQuality.Low, repository.listImageQuality.first())
    }

    /** Reads the items of a ready list, as a screen would. */
    private fun <T : Any> TestScope.itemsOf(paging: PagingData<T>): List<T> {
        val presenter = object : PagingDataPresenter<T>(mainContext = backgroundScope.coroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit
        }
        backgroundScope.launch { presenter.collectFrom(paging) }

        return presenter.snapshot().items
    }
}