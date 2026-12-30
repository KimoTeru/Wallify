package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The scale of blur radii. */
data class AppBlurs(
    val smallExtra: Dp = 4.dp,
    val small: Dp = 10.dp,
    val medium: Dp = 20.dp,
    val large: Dp = 30.dp
)

/** Blur radii of the theme in the composition, read through `AppTheme.blur`. */
val LocalBlurs = staticCompositionLocalOf { AppBlurs() }