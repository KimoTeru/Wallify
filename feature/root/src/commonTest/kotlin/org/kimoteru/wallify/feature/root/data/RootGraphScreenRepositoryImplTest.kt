package org.kimoteru.wallify.feature.root.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository

class RootGraphScreenRepositoryImplTest {

    private val downloadRepository = FakeDownloadRepository()

    private val repository = RootGraphScreenRepositoryImpl(
        authRepository = FakeAuthRepository(),
        settingsRepository = FakeUserSettingsRepository(),
        userRepository = FakeUserRepository(),
        downloadRepository = downloadRepository,
        wallpaperRepository = FakeWallpaperRepository(),
        connectivityRepository = FakeConnectivityRepository()
    )

    @Test
    fun savedPhotoIsShownInItsFolder() = runTest {
        repository.showDownload("lake")

        assertEquals(listOf("lake"), downloadRepository.revealed)
        assertEquals(emptyList<String>(), downloadRepository.opened)
    }

    /** A phone has no way to the folder of a photo. */
    @Test
    fun savedPhotoIsOpenedWhereItsFolderCannotBeShown() = runTest {
        downloadRepository.canReveal = false

        repository.showDownload("lake")

        assertEquals(listOf("lake"), downloadRepository.opened)
        assertEquals(emptyList<String>(), downloadRepository.revealed)
    }
}