package org.kimoteru.wallify.core.designsystem.ui.indicator

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** The length of the spinning arc in degrees; the rest of the circle is the gap that shows the motion. */
private const val ARC_SWEEP = 240f

/**
 * Spinning arc that turns into a check mark when [isCompleted]. The rotation runs on every frame, so the arc, the
 * check, the brush and the stroke are built once per size ([drawWithCache]) and the animated values are read only
 * while drawing.
 */
@Composable
fun DefaultProgressIndicator(
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color

    val motion = rememberIndicatorMotion(isCompleted)
    val arcColor = appColor.text.subtitle
    val checkColor = appColor.basic.primary
    val strokeWidth = appSize.progressIndicator.strokeWidthSmall

    Spacer(
        modifier = modifier
            .size(appSize.progressIndicator.sizeMedium)
            .drawWithCache {
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)

                drawIndicator(motion, indicatorShapes(stroke, arcColor, checkColor))
            }
    )
}

/** The animated values of [DefaultProgressIndicator], held as states so that only drawing reads them. */
private class IndicatorMotion(
    /** The turn of the arc in degrees. */
    val rotation: State<Float>,
    /** How opaque the arc is. */
    val arcAlpha: State<Float>,
    /** How opaque the check mark is. */
    val checkAlpha: State<Float>
)

/** The objects of [DefaultProgressIndicator] built once per size. */
private class IndicatorShapes(
    /** The fading color of the arc. */
    val brush: Brush,
    /** The line of both the arc and the check mark. */
    val stroke: Stroke,
    /** The middle of the indicator, the arc turns around it. */
    val center: Offset,
    /** The top left corner of the square of the arc. */
    val arcTopLeft: Offset,
    /** The square of the arc. */
    val arcSize: Size,
    /** The line of the check mark. */
    val check: Path,
    /** The color of the check mark. */
    val checkColor: Color
)

/** Starts the endless turn of the arc and the change from the arc to the check mark. */
@Composable
private fun rememberIndicatorMotion(isCompleted: Boolean): IndicatorMotion {
    val appDurationAnim = AppTheme.durationAnim

    val rotation = rememberInfiniteTransition()
        .animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(appDurationAnim.large, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )

    val transition = updateTransition(targetState = isCompleted)
    val arcAlpha = transition.animateFloat(
        transitionSpec = { tween(appDurationAnim.small) }
    ) {
        if (it) 0f else 1f
    }
    val checkAlpha = transition.animateFloat(
        transitionSpec = { tween(durationMillis = appDurationAnim.small, delayMillis = appDurationAnim.small) }
    ) {
        if (it) 1f else 0f
    }

    return IndicatorMotion(rotation, arcAlpha, checkAlpha)
}

/** The arc and the check mark that fit the current size. */
private fun CacheDrawScope.indicatorShapes(
    stroke: Stroke,
    arcColor: Color,
    checkColor: Color
): IndicatorShapes {
    val radius = size.minDimension / 2 - stroke.width
    val center = Offset(size.width / 2, size.height / 2)

    return IndicatorShapes(
        brush = Brush.sweepGradient(colors = listOf(Color.Transparent, arcColor, arcColor, Color.Transparent)),
        stroke = stroke,
        center = center,
        arcTopLeft = Offset(center.x - radius, center.y - radius),
        arcSize = Size(radius * 2, radius * 2),
        check = checkPath(center, radius),
        checkColor = checkColor
    )
}

/** The check mark drawn inside the circle of the given center and radius. */
private fun checkPath(
    center: Offset,
    radius: Float
): Path = Path().apply {
    moveTo(center.x - radius * 0.6f, center.y)
    lineTo(center.x - radius * 0.15f, center.y + radius * 0.4f)
    lineTo(center.x + radius * 0.6f, center.y - radius * 0.5f)
}

/** Draws every frame from the ready shapes; a part that is fully transparent is skipped. */
private fun CacheDrawScope.drawIndicator(
    motion: IndicatorMotion,
    shapes: IndicatorShapes
): DrawResult = onDrawBehind {
    val arcAlpha = motion.arcAlpha.value
    val checkAlpha = motion.checkAlpha.value

    if (arcAlpha > 0f) {
        drawArcAt(motion.rotation.value, shapes)
    }

    if (checkAlpha > 0f) {
        drawPath(path = shapes.check, color = shapes.checkColor, style = shapes.stroke, alpha = checkAlpha)
    }
}

/** Draws the arc turned by [rotation] degrees. */
private fun DrawScope.drawArcAt(
    rotation: Float,
    shapes: IndicatorShapes
) {
    rotate(rotation, pivot = shapes.center) {
        drawArc(
            brush = shapes.brush,
            startAngle = 0f,
            sweepAngle = ARC_SWEEP,
            useCenter = false,
            topLeft = shapes.arcTopLeft,
            size = shapes.arcSize,
            style = shapes.stroke
        )
    }
}