package org.kimoteru.wallify.feature.root.presentation.components

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.kimoteru.wallify.feature.root.domain.RootGraphScreenRepository

/** The data of the root screen as the test sets it through the shared fakes; [shownDownloads] records the asks. */
internal class FakeRootGraphScreenRepository(
    authRepository: FakeAuthRepository,
    settingsRepository: FakeUserSettingsRepository,
    private val userRepository: FakeUserRepository,
    private val downloadRepository: FakeDownloadRepository,
    private val wallpaperRepository: FakeWallpaperRepository,
    private val connectivityRepository: FakeConnectivityRepository
) : RootGraphScreenRepository {

    /** The downloads whose files were asked to be shown. */
    val shownDownloads = mutableListOf<String>()

    override val isSignedIn = authRepository.isSignedIn
    override val isOnline = connectivityRepository.isOnline
    override val currentUserLoadError = userRepository.currentUserLoadError
    override val userSettings = settingsRepository.observe()
    override val downloadResults = downloadRepository.results
    override val wallpaperResults = wallpaperRepository.results

    override fun startWatchingNetwork() = connectivityRepository.start()

    override fun stopWatchingNetwork() = connectivityRepository.stop()

    override fun retryCurrentUserLoad() = userRepository.retryCurrentUserLoad()

    override fun retryDownload(id: String) = downloadRepository.retry(id)

    override suspend fun showDownload(id: String): Response<Unit> {
        shownDownloads += id
        return Response.Success(Unit)
    }

    override fun setWallpaper(photo: Photo, placement: WallpaperPlacement) =
        wallpaperRepository.set(photo, placement)
}