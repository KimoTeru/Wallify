package org.kimoteru.wallify.core.platform.managers.wallpaper

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen

/** Puts a picture on the desktop (every screen of a computer) or on the home and the lock screen of a phone. */
interface WallpaperSetter {

    /** What this system allows with the lock screen. */
    val lockScreen: LockScreenWallpaper

    /** Width / height of the screen the picture will fill. */
    val screenRatio: Float

    /**
     * [location] is a photo saved by `PhotoFileStore`, it may be deleted later. [name] tells the pictures apart.
     * [WallpaperScreen.Lock] alone is asked for only with [LockScreenWallpaper.Own]. Only the framed part of the
     * photo is given to the system, so it has nothing to cut by itself.
     */
    suspend fun set(location: String, name: String, placement: WallpaperPlacement): Response<Unit>

    /** For [LockScreenWallpaper.InSettings]: the page where the user chooses the picture. */
    suspend fun openLockScreenSettings(): Response<Unit>
}