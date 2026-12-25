package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange

/** Puts photos on the desktop. The work goes on when the screen of the photo is closed. */
interface WallpaperRepository {

    /** The running change or the last successful one; `null` before the first and after a failed one. */
    val change: StateFlow<WallpaperChange?>

    /** How every change ended, once. */
    val results: SharedFlow<WallpaperResult>

    /** Another photo takes the place of the one being set; the same photo is not set twice at once. */
    fun set(photo: Photo)
}

sealed interface WallpaperResult {
    val photo: Photo

    data class Changed(override val photo: Photo) : WallpaperResult
    data class Failed(override val photo: Photo, val error: ResponseError) : WallpaperResult
}