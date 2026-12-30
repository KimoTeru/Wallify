package org.kimoteru.wallify.core.model.wallpaper

import org.kimoteru.wallify.core.model.photo.Photo

/** The photo that is being put on the desktop or was put there last. */
data class WallpaperChange(
    val photo: Photo,
    val stage: WallpaperStage
)

/** Where a wallpaper is seen. */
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

/**
 * The screens the photo goes to and how the user has framed it for each of them. [screenRatio] is the width / height of
 * the screen that was framed: the device may be turned by the time the picture is set.
 */
data class WallpaperPlacement(
    val crops: Map<WallpaperScreen, WallpaperCrop>,
    val screenRatio: Float
)

/** What a system lets an app do with the picture of the lock screen. */
enum class LockScreenWallpaper {

    /** The app sets it apart from the home screen. */
    Own,

    /** It is always the picture of the desktop. */
    SameAsHome,

    /** Only the user sets it, in the settings of the system. */
    InSettings,

    /** There is no common way to it. */
    Unknown
}

/** The steps the user sees: only the download has a length that can be told. */
sealed interface WallpaperStage {

    /** The wallpaper is still being set: the same photo is not asked for again. */
    val isRunning: Boolean
        get() = this != Done

    /** The backend is asked for the original. */
    data object Preparing : WallpaperStage

    /** [progress] is 0…1. */
    data class Downloading(val progress: Float) : WallpaperStage

    /** The system takes the picture. */
    data object Applying : WallpaperStage

    /** The wallpaper is set. */
    data object Done : WallpaperStage
}