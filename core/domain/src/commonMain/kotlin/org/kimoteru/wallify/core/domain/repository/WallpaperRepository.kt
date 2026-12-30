package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement

/** Puts photos on the desktop and on the lock screen. The work goes on when the screen of the photo is closed. */
interface WallpaperRepository {

    /** What this system allows with the lock screen, to decide which choices to offer. */
    val lockScreen: LockScreenWallpaper

    /** Width / height of the screen the photo will fill. */
    val screenRatio: Float

    /** The running change or the last successful one; `null` before the first and after a failed one. */
    val change: StateFlow<WallpaperChange?>

    /** How every change ended, once. */
    val results: SharedFlow<WallpaperResult>

    /**
     * The top of [photo] is even enough, the sky or a wall, to go on over it as a fill of its color. `false` too when
     * the photo cannot be looked at.
     */
    suspend fun hasCalmTop(photo: Photo): Boolean

    /** Another photo takes the place of the one being set; the same photo is not set twice at once. */
    fun set(photo: Photo, placement: WallpaperPlacement)

    /** The page of the system for [LockScreenWallpaper.InSettings]. */
    suspend fun openLockScreenSettings(): Response<Unit>
}

/** How one change of the wallpaper ended, to tell the user once. */
sealed interface WallpaperResult {
    /** The photo that was being set. */
    val photo: Photo

    /** The photo is on the screens. */
    data class Changed(override val photo: Photo) : WallpaperResult

    /** The change failed; [placement] is what was asked for, so it can be repeated. */
    data class Failed(
        override val photo: Photo,
        val placement: WallpaperPlacement,
        val error: ResponseError
    ) : WallpaperResult
}