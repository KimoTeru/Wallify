package org.kimoteru.wallify.feature.splash.presentation.ui.utils

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * The ends of the strokes of the letter of the app icon. They and the sizes below are in the units of
 * `ic_launcher_foreground.xml`.
 */
private val LetterPoints = listOf(
    Offset(32.4f, 41.04f),
    Offset(43.92f, 66.96f),
    Offset(54f, 48.24f),
    Offset(64.08f, 66.96f),
    Offset(75.6f, 41.04f)
)

/** How thick a stroke of the letter is. */
private const val STROKE_WIDTH = 9.36f

/** Where the letter begins from the left in the icon. */
private const val LETTER_LEFT = 27.72f

/** Where the letter begins from the top in the icon. */
private const val LETTER_TOP = 36.36f

/** How wide the letter is in the icon. */
private const val LETTER_WIDTH = 52.56f

/** How tall the letter is in the icon. */
private const val LETTER_HEIGHT = 35.28f

/** The strokes that go up lie under the ones that go down. */
private val DrawingOrder = listOf(1, 3, 0, 2)

/** A stroke takes a third of the time, and the next one starts a little before it ends: the hand does not stop. */
private const val STROKE_SHARE = 1f / 3f

/** How long after the previous stroke the next one starts, as a share of the whole time. */
private const val STROKE_STEP = 2f / 9f

/**
 * The letter of the app icon, written stroke after stroke as [progress] goes from 0 to 1, in the way and at the size
 * of the system splash of Android (`ic_splash.xml`). [progress] is read only while drawing.
 */
@Composable
internal fun SplashMark(
    modifier: Modifier = Modifier,
    progress: () -> Float
) {
    val appSize = AppTheme.size
    val appGradient = AppTheme.gradient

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
                val share = ((progress() - STROKE_STEP * index) / STROKE_SHARE).coerceIn(0f, 1f)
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