package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The scale of border widths. */
data class AppBorderWidths(
    val small: Dp = 1.dp,
    val medium: Dp = 2.dp,
    val large: Dp = 3.dp
)

/** Outline widths of the theme in the composition, read through `AppTheme.borderWidth`. */
val LocalBorderWidths = staticCompositionLocalOf { AppBorderWidths() }