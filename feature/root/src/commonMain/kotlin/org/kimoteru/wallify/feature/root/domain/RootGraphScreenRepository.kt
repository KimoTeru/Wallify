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

/** Data of the root screen: what is true for the whole app and what has ended, whatever screen is open. */
interface RootGraphScreenRepository {

    /** Whether there is a session; decides between the sign-in and the main screens. */
    val isSignedIn: Flow<Boolean>

    /** Whether there is internet; watched between [startWatchingNetwork] and [stopWatchingNetwork]. */
    val isOnline: StateFlow<Boolean>

    /** Why the signed-in user could not be loaded, `null` while there is no failure; told with a repeat. */
    val currentUserLoadError: StateFlow<ResponseError?>

    /** The choices of the user that the apps and every screen are drawn by. */
    val userSettings: Flow<UserSettings>

    /** How every download ended, once. */
    val downloadResults: SharedFlow<DownloadResult>

    /** How every change of the wallpaper ended, once. */
    val wallpaperResults: SharedFlow<WallpaperResult>

    /** Starts to watch the internet: the app is in the foreground. */
    fun startWatchingNetwork()

    /** Stops to watch the internet: the app is paused. */
    fun stopWatchingNetwork()

    /** Loads the signed-in user again after a failure. */
    fun retryCurrentUserLoad()

    /** Downloads the failed photo of the download [id] again. */
    fun retryDownload(id: String)

    /** Shows the saved file of the download [id]: in its folder where the system can, else opens it. */
    suspend fun showDownload(id: String): Response<Unit>

    /** Sets [photo] as the wallpaper again, the way [placement] asked. */
    fun setWallpaper(photo: Photo, placement: WallpaperPlacement)
}