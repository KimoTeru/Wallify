package org.kimoteru.wallify.core.model.wallpaper

import org.kimoteru.wallify.core.model.photo.Photo

/** The photo that is being put on the desktop or was put there last. */
data class WallpaperChange(
    val photo: Photo,
    val stage: WallpaperStage
)

/** The steps the user sees: only the download has a length that can be told. */
sealed interface WallpaperStage {

    /** The backend is asked for the original. */
    data object Preparing : WallpaperStage

    /** [progress] is 0…1. */
    data class Downloading(val progress: Float) : WallpaperStage

    /** The system takes the picture. */
    data object Applying : WallpaperStage

    data object Done : WallpaperStage
}