package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The root provides the user's choice through [LocalPhotoGridMode], like a theme. A screen with its own layout passes
 * `mode` to the grid and the cards instead of providing the local again.
 */
enum class PhotoGridMode {
    Masonry,
    Grid,
    List
}

val LocalPhotoGridMode = staticCompositionLocalOf { PhotoGridMode.Masonry }

/** `null` lets the window decide. */
val LocalPhotoGridColumns = staticCompositionLocalOf<Int?> { null }