package org.kimoteru.wallify.core.designsystem.ui.window

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corner that the buttons of a desktop window take: [startWidth] on macOS, [endWidth] on Windows and Linux.
 * [dragModifier] lets a bar move the window, empty where the system does that itself. Zero on Android and in full
 * screen.
 */
@Immutable
data class WindowCaption(
    val height: Dp = 0.dp,
    val startWidth: Dp = 0.dp,
    val endWidth: Dp = 0.dp,
    val dragModifier: Modifier = Modifier
) {
    fun withCoveredStart(): WindowCaption = copy(startWidth = 0.dp)
}

/** The desktop app provides it through `AppTheme`; a panel that covers the corner itself clears it for the screens. */
val LocalWindowCaption = compositionLocalOf { WindowCaption() }