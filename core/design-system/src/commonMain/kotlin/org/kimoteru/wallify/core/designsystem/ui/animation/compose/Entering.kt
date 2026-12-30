package org.kimoteru.wallify.core.designsystem.ui.animation.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

private const val START_SCALE = 0.96f

private const val BLOCK_DELAY_MILLIS = 60

/** `null` [delayMillis] shows at once. Only the layer changes: a cascade of cards composes and measures nothing. */
@Composable
internal fun Modifier.entering(delayMillis: Int?, isRising: Boolean = true): Modifier {
    val appMotion = AppTheme.motion
    val appPadding = AppTheme.padding
    val appDurationAnim = AppTheme.durationAnim

    val isEntering = delayMillis != null && appDurationAnim.small > 0 && appMotion.isEnabledEntrances
    val progress = remember(delayMillis) { Animatable(if (isEntering) 0f else 1f) }

    LaunchedEffect(progress) {
        if (isEntering) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = appDurationAnim.small,
                    delayMillis = delayMillis,
                    easing = LinearOutSlowInEasing
                )
            )
        }
    }

    return graphicsLayer {
        val shown = progress.value
        val scale = START_SCALE + (1f - START_SCALE) * shown

        alpha = shown

        if (isRising) {
            scaleX = scale
            scaleY = scale
            translationY = appPadding.large.toPx() * (1f - shown)
        }
    }
}

/** Happens once, when the screen opens, not after a rotation or on the way back to it. */
@Composable
fun Modifier.enteringBlock(order: Int = 0): Modifier {
    var wasShown by rememberSaveable { mutableStateOf(false) }
    val delayMillis = remember { if (wasShown) null else order * BLOCK_DELAY_MILLIS }

    LaunchedEffect(Unit) { wasShown = true }

    return entering(delayMillis = delayMillis)
}