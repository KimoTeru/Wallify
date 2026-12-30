package org.kimoteru.wallify.feature.collections.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

/** What the screen of a collection takes out of the shared repositories. */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectionScreenRepositoryImplTest {

    private val userRepository = FakeUserRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val repository = CollectionScreenRepositoryImpl(
        collectionRepository = FakeCollectionRepository(),
        userRepository = userRepository,
        settingsRepository = settingsRepository
    )

    @Test
    fun onlyTheIdOfTheSignedInUserIsTold() = runTest(UnconfinedTestDispatcher()) {
        userRepository.currentUser.value = null
        val ids = mutableListOf<String?>()
        backgroundScope.launch { repository.currentUserId.toList(ids) }

        userRepository.currentUser.value = user("u1")

        assertEquals(listOf(null, "u1"), ids)
    }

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