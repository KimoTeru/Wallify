package org.kimoteru.wallify.core.model.wallpaper

import org.kimoteru.wallify.core.model.photo.Photo

data class WallpaperChange(
    val photo: Photo,
    val stage: WallpaperStage
)

enum class WallpaperScreen { Home, Lock }

/**
 * The part of a photo that fills the screen: its edges as shares of the sides, 0…1 from the top left. An edge may be
 * past the photo (below 0, above 1): the colors of its edge go on there ([WallpaperLayer]).
 */
data class WallpaperCrop(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/** [screenRatio] is width / height of the screen that was framed: the device may be turned by the time it is set. */
data class WallpaperPlacement(
    val crops: Map<WallpaperScreen, WallpaperCrop>,
    val screenRatio: Float
)

enum class LockScreenWallpaper {

    /** The app sets it apart from the home screen. */
    Own,

    SameAsHome,

    InSettings,

    /** There is no common way to it. */
    Unknown
}

sealed interface WallpaperStage {

    /** The wallpaper is still being set: the same photo is not asked for again. */
    val isRunning: Boolean
        get() = this != Done

    /** The backend is asked for the original. */
    data object Preparing : WallpaperStage

    /** [progress] is 0…1. */
    data class Downloading(val progress: Float) : WallpaperStage

    data object Applying : WallpaperStage

    data object Done : WallpaperStage
}