package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Which kinds of motion the user has left on; how long they last is [AppDurationAnim]. [transitions] are the ways from
 * screen to screen, [entrances] is how cards and blocks come in, [presses] is how a control gives way under a finger
 * and how its icon moves, and [parallax] is a photo that lags behind the list it scrolls with. What only shows a state
 * (a fade, a tint, the mark of a chosen tab) stays in any case.
 */
@Immutable
data class AppMotion(
    val transitions: Boolean = true,
    val entrances: Boolean = true,
    val presses: Boolean = true,
    val parallax: Boolean = true
)

val LocalMotion = staticCompositionLocalOf { AppMotion() }