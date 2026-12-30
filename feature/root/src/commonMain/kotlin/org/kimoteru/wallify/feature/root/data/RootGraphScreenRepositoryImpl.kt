package org.kimoteru.wallify.feature.root.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.feature.root.domain.RootGraphScreenRepository
import org.koin.core.annotation.Factory

/** Takes the data of the root screen from the shared repositories. */
@Factory
internal class RootGraphScreenRepositoryImpl(
    authRepository: AuthRepository,
    settingsRepository: UserSettingsRepository,
    private val userRepository: UserRepository,
    private val downloadRepository: DownloadRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val connectivityRepository: ConnectivityRepository
) : RootGraphScreenRepository {

    override val isSignedIn: Flow<Boolean> = authRepository.isSignedIn

    override val isOnline: StateFlow<Boolean> = connectivityRepository.isOnline

    override val currentUserLoadError: StateFlow<ResponseError?> = userRepository.currentUserLoadError

    override val userSettings: Flow<UserSettings> = settingsRepository.observe()

    override val downloadResults: SharedFlow<DownloadResult> = downloadRepository.results

    override val wallpaperResults: SharedFlow<WallpaperResult> = wallpaperRepository.results

    override fun startWatchingNetwork() = connectivityRepository.start()

    override fun stopWatchingNetwork() = connectivityRepository.stop()

    override fun retryCurrentUserLoad() = userRepository.retryCurrentUserLoad()

    override fun retryDownload(id: String) = downloadRepository.retry(id)

    override suspend fun showDownload(id: String): Response<Unit> {
        return if (downloadRepository.canReveal) downloadRepository.reveal(id) else downloadRepository.open(id)
    }

    override fun setWallpaper(photo: Photo, placement: WallpaperPlacement) =
        wallpaperRepository.set(photo, placement)
}