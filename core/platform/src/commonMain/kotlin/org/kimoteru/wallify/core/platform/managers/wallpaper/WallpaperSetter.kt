package org.kimoteru.wallify.core.platform.managers.wallpaper

import org.kimoteru.wallify.core.common.response.Response

/** Puts a picture on the desktop (every screen of a computer) or on the home screen of a phone. */
interface WallpaperSetter {

    /** [location] is a photo saved by `PhotoFileStore`, it may be deleted later. [name] tells the pictures apart. */
    suspend fun set(location: String, name: String): Response<Unit>
}