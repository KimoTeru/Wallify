package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * [blackOverlayGradient] darkens the bottom of a picture, so text on it is read. [mark] are the strokes of the app icon
 * in the order they are written, each from the top of the letter down.
 */
data class AppGradient(
    val blackOverlayGradient: List<Color> = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.72f)
    ),
    val mark: List<List<Color>> = listOf(
        listOf(Color(0xFF7FB2FF), Color(0xFF6A5CFF)),
        listOf(Color(0xFFE45BC0), Color(0xFF8A4DF5)),
        listOf(Color(0xFFF05FB5), Color(0xFFFF6F7D)),
        listOf(Color(0xFFFFC062), Color(0xFFFF7A6B))
    )
)

/** Gradients of the theme in the composition, read through `AppTheme.gradient`. */
val LocalGradients = staticCompositionLocalOf { AppGradient() }