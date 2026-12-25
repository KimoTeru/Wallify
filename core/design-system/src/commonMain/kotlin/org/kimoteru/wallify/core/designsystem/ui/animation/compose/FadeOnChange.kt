package org.kimoteru.wallify.core.designsystem.ui.animation.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * Fades the content in when [key] changes, but not when it first appears. For a layout that takes another shape at a
 * window width (the number of columns, one pane or two): between these widths it follows the window edge at once, and
 * the short fade hides the jump at them. The dimmed value is set in the composition that brings the new shape, so the
 * shape is never drawn at full strength first.
 */
@Composable
fun Modifier.fadeOnChange(key: Any): Modifier {
    val appAlpha = AppTheme.alpha
    val appDurationAnim = AppTheme.durationAnim

    val shownKey = remember { arrayOf(key) }
    val alpha = remember(key) {
        Animatable(if (shownKey[0] == key) appAlpha.full else appAlpha.mediumSpecial).also { shownKey[0] = key }
    }

    LaunchedEffect(alpha) {
        alpha.animateTo(appAlpha.full, tween(appDurationAnim.small))
    }

    return graphicsLayer { this.alpha = alpha.value }
}