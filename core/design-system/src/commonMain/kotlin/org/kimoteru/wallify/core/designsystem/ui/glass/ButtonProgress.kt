package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha

/** Width of the wave of an endless progress as a share of the button. */
private const val WAVE_SHARE = 0.5f

/** What a [GlassButton] shows while its action runs. */
@Immutable
sealed interface ButtonProgress {

    /** The action knows how much of it is done, 0…1: the button is filled. The number in its text is percents. */
    data class Share(val value: Float) : ButtonProgress

    /** The length is unknown: a wave goes over the button, and a circle turns in place of the icon. */
    data object Endless : ButtonProgress
}

/** A screen reader hears the progress; the endless one is a wave too. Only drawing changes on a frame of it. */
@Composable
internal fun Modifier.buttonProgress(progress: ButtonProgress, contentColor: Color): Modifier = when (progress) {
    is ButtonProgress.Share -> semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(current = progress.value, range = 0f..1f)
    }

    is ButtonProgress.Endless -> waving(contentColor)
}

/** A light wave of [contentColor] that runs over the button again and again. */
@Composable
private fun Modifier.waving(contentColor: Color): Modifier {
    val appAlpha = AppTheme.alpha
    val appDurationAnim = AppTheme.durationAnim

    val way = rememberInfiniteTransition(label = "buttonWave").animateFloat(
        initialValue = -WAVE_SHARE,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(appDurationAnim.large, easing = LinearEasing)),
        label = "buttonWaveWay"
    )
    val crest = contentColor.withAlpha(appAlpha.small)

    return semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
        .drawBehind {
            val start = size.width * way.value
            val end = start + size.width * WAVE_SHARE

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, crest, Color.Transparent),
                    startX = start,
                    endX = end
                ),
                topLeft = Offset(x = start, y = 0f),
                size = Size(width = end - start, height = size.height)
            )
        }
}