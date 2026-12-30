package org.kimoteru.wallify.feature.root.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement

interface RootGraphScreenRepository {

    val isSignedIn: Flow<Boolean>

    /** Watched only between [startWatchingNetwork] and [stopWatchingNetwork]. */
    val isOnline: StateFlow<Boolean>

    /** `null` while there is no failure. */
    val currentUserLoadError: StateFlow<ResponseError?>

    val userSettings: Flow<UserSettings>

    /** Each result is told once. */
    val downloadResults: SharedFlow<DownloadResult>

    /** Each result is told once. */
    val wallpaperResults: SharedFlow<WallpaperResult>

    fun startWatchingNetwork()

    fun stopWatchingNetwork()

    fun retryCurrentUserLoad()

    fun retryDownload(id: String)

    /** Shows the file in its folder where the system can, else opens it. */
    suspend fun showDownload(id: String): Response<Unit>

    fun setWallpaper(photo: Photo, placement: WallpaperPlacement)
}