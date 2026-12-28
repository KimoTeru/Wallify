package org.kimoteru.wallify.core.designsystem.ui.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** From 0 to 1 when a chart appears: its bars grow to their values. Read it while drawing. */
@Composable
internal fun rememberGrowth(): State<Float> {
    val appDurationAnim = AppTheme.durationAnim

    val growth = remember { Animatable(0f) }

    LaunchedEffect(growth) {
        growth.animateTo(1f, tween(durationMillis = appDurationAnim.medium, easing = FastOutSlowInEasing))
    }

    return growth.asState()
}