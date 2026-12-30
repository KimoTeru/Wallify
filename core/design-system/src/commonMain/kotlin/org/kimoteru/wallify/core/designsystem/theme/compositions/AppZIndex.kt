package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf

/** The order of the layers that float over a screen: the higher value is drawn on top. */
data class AppZIndex(
    val dialogs: Float = 2f,
    val notifications: Float = 1f,
    val bottomSheet: Float = 1.5f,
    val dropdown: Float = 1.25f
)

/** Layer order of the theme in the composition, read through `AppTheme.zIndex`. */
val LocalZIndex = staticCompositionLocalOf { AppZIndex() }