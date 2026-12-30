package org.kimoteru.wallify.feature.topics.data

import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class TopicsScreenRepositoryImplTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val topicRepository = FakeTopicRepository()
    private val settingsRepository = FakeUserSettingsRepository(UserSettings(listImageQuality = ImageQuality.Medium))
    private val repository = TopicsScreenRepositoryImpl(topicRepository, settingsRepository)

    @Test
    fun featuredTopicsComeWithoutDrawings() = runTest(dispatcher) {
        val presenter = object : PagingDataPresenter<Topic>(mainContext = dispatcher) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<Topic>) = Unit
        }

        backgroundScope.launch { repository.topics.collectLatest { data -> presenter.collectFrom(data) } }

        assertEquals(listOf("nature", "travel"), presenter.snapshot().items.map { topic -> topic.slug })
        assertEquals(listOf<TopicsOrder?>(TopicsOrder.Featured), topicRepository.topicOrders)
    }

    @Test
    fun photosOfATopicAreAskedForWithTheFilters() = runTest(dispatcher) {
        repository.getTopicPhotosFlow("travel", PhotoOrientation.Portrait, PhotosOrder.Popular)

        assertEquals(listOf("travel"), topicRepository.photoRequests)
        assertEquals(PhotoOrientation.Portrait to PhotosOrder.Popular, topicRepository.photoFilters.single())
    }

    @Test
    fun onlyAChangeOfTheListQualityIsTold() = runTest(dispatcher) {
        val qualities = mutableListOf<ImageQuality>()
        backgroundScope.launch { repository.listImageQuality.toList(qualities) }

        val settings = settingsRepository.settings.value
        settingsRepository.settings.value = settings.copy(downloadImageQuality = ImageQuality.Low)
        settingsRepository.settings.value = settings.copy(listImageQuality = ImageQuality.Low)

        assertEquals(listOf(ImageQuality.Medium, ImageQuality.Low), qualities)
    }
}