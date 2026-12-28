package org.kimoteru.wallify.core.designsystem.ui.window

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corner of a desktop window that its buttons take. The app draws over the whole window, without an empty title
 * bar above it: only what stands in the corner itself steps aside. The buttons are [height] high and take
 * [startWidth] at the start (macOS) or [endWidth] at the end (Windows, Linux). [dragModifier] lets a bar move the
 * window; it is empty where the system does that itself. Everything is zero on Android and in a full-screen window.
 */
@Immutable
data class WindowCaption(
    val height: Dp = 0.dp,
    val startWidth: Dp = 0.dp,
    val endWidth: Dp = 0.dp,
    val dragModifier: Modifier = Modifier
) {
    /** The start corner is covered by a panel, so nothing beside it has to step aside for the buttons. */
    fun withCoveredStart(): WindowCaption = copy(startWidth = 0.dp)
}

/** The desktop app provides it through `AppTheme`; a panel that covers the corner itself clears it for the screens. */
val LocalWindowCaption = compositionLocalOf { WindowCaption() }