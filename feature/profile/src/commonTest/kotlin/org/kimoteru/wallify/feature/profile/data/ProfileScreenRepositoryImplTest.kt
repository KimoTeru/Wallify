package org.kimoteru.wallify.feature.profile.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

/** What the profile screen takes out of the shared repositories. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileScreenRepositoryImplTest {

    private val settingsRepository = FakeUserSettingsRepository()
    private val repository = ProfileScreenRepositoryImpl(FakeUserRepository(), settingsRepository)

    @Test
    fun onlyAChangeOfTheListQualityIsTold() = runTest(UnconfinedTestDispatcher()) {
        val qualities = mutableListOf<ImageQuality>()
        backgroundScope.launch { repository.listImageQuality.toList(qualities) }
        val settings = settingsRepository.settings.value

        settingsRepository.settings.value = settings.copy(downloadImageQuality = ImageQuality.Low)
        settingsRepository.settings.value = settings.copy(listImageQuality = ImageQuality.Low)

        assertEquals(listOf(settings.listImageQuality, ImageQuality.Low), qualities)
    }
}