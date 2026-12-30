package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/** What only shows a state (a fade, a tint, the mark of a chosen tab) stays whatever the user has turned off. */
@Immutable
data class AppMotion(
    val isEnabledTransitions: Boolean = true,
    val isEnabledEntrances: Boolean = true,
    val isEnabledPresses: Boolean = true,
    val isEnabledParallax: Boolean = true
)

val LocalMotion = staticCompositionLocalOf { AppMotion() }