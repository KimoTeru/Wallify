package org.kimoteru.wallify.feature.random.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class RandomScreenRepositoryImplTest {

    private val photoRepository = FakePhotoRepository()
    private val settingsRepository = FakeUserSettingsRepository(UserSettings(listImageQuality = ImageQuality.Medium))
    private val repository = RandomScreenRepositoryImpl(photoRepository, settingsRepository)

    @Test
    fun setIsAskedForWithTheFiltersAndTheRefresh() = runTest {
        photoRepository.answer = { Response.Success(emptyList<Photo>()) }
        val query = RandomPhotoQuery(orientation = PhotoOrientation.Portrait)

        repository.getRandomPhotos(query = query, forceRefresh = false)

        assertEquals(listOf(query), photoRepository.queries)
        assertEquals(listOf(false), photoRepository.requests)
    }

    @Test
    fun onlyAChangeOfTheListQualityIsTold() = runTest(UnconfinedTestDispatcher()) {
        val qualities = mutableListOf<ImageQuality>()
        backgroundScope.launch { repository.listImageQuality.toList(qualities) }

        val settings = settingsRepository.settings.value
        settingsRepository.settings.value = settings.copy(downloadImageQuality = ImageQuality.Low)
        settingsRepository.settings.value = settings.copy(listImageQuality = ImageQuality.Low)

        assertEquals(listOf(ImageQuality.Medium, ImageQuality.Low), qualities)
    }
}