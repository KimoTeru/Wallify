package org.kimoteru.wallify.feature.splash.presentation.ui.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** These points and the sizes below are in the units of `ic_launcher_foreground.xml`. */
private val LetterPoints = listOf(
    Offset(32.4f, 41.04f),
    Offset(43.92f, 66.96f),
    Offset(54f, 48.24f),
    Offset(64.08f, 66.96f),
    Offset(75.6f, 41.04f)
)

private const val STROKE_WIDTH = 9.36f
private const val LETTER_LEFT = 27.72f
private const val LETTER_TOP = 36.36f
private const val LETTER_WIDTH = 52.56f
private const val LETTER_HEIGHT = 35.28f

/** The strokes that go up lie under the ones that go down. */
private val DrawingOrder = listOf(1, 3, 0, 2)

/** A stroke takes a third of the time, and the next one starts a little before it ends: the hand does not stop. */
private const val STROKE_SHARE = 1f / 3f

/** A share of the whole time, not of one stroke. */
private const val STROKE_STEP = 2f / 9f

private const val ERASING_MILLIS = 600

/** A computer has no splash of the system before this one: without the pause nobody would see the whole mark. */
private const val WHOLE_MILLIS = 300

/**
 * At the size the system splash of Android draws `ic_launcher_foreground.xml`, so it goes on from that one. Erases
 * itself the way a letter is written, from the end to the start.
 */
@Composable
internal fun SplashMark(
    modifier: Modifier = Modifier,
    onEndAnimation: () -> Unit
) {
    val appSize = AppTheme.size
    val appGradient = AppTheme.gradient
    val appDurationAnim = AppTheme.durationAnim

    val currentOnEndAnimation by rememberUpdatedState(onEndAnimation)
    val progress = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        if (appDurationAnim.medium > 0) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(ERASING_MILLIS, delayMillis = WHOLE_MILLIS, easing = LinearEasing)
            )
        }
        currentOnEndAnimation()
    }

    val brushes = remember(appGradient) {
        appGradient.mark.map { colors ->
            Brush.verticalGradient(colors = colors, startY = LetterPoints[0].y, endY = LetterPoints[1].y)
        }
    }

    Canvas(modifier = modifier.size(appSize.splash.mark)) {
        withTransform({
            scale(size.width / LETTER_WIDTH, size.height / LETTER_HEIGHT, pivot = Offset.Zero)
            translate(left = -LETTER_LEFT, top = -LETTER_TOP)
        }) {
            DrawingOrder.forEach { index ->
                val share = ((progress.value - STROKE_STEP * index) / STROKE_SHARE).coerceIn(0f, 1f)
                if (share > 0f) {
                    val start = LetterPoints[index]
                    drawLine(
                        brush = brushes[index],
                        start = start,
                        end = lerp(start, LetterPoints[index + 1], FastOutSlowInEasing.transform(share)),
                        strokeWidth = STROKE_WIDTH,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}