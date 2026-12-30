package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Which kinds of motion the user has left on; how long they last is [AppDurationAnim]. [isEnabledTransitions] are
 * the ways from screen to screen, [isEnabledEntrances] is how cards and blocks come in, [isEnabledPresses] is how a
 * control gives way under a finger and how its icon moves, and [isEnabledParallax] is a photo that lags behind the
 * list it scrolls with. What only shows a state (a fade, a tint, the mark of a chosen tab) stays in any case.
 */
@Immutable
data class AppMotion(
    val isEnabledTransitions: Boolean = true,
    val isEnabledEntrances: Boolean = true,
    val isEnabledPresses: Boolean = true,
    val isEnabledParallax: Boolean = true
)

/** The motion of the theme in the composition, read through `AppTheme.motion`. */
val LocalMotion = staticCompositionLocalOf { AppMotion() }