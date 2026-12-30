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

/** In degrees; the rest of the circle is the gap that shows the motion. */
private const val ARC_SWEEP = 240f

/**
 * The rotation runs on every frame, so the arc, the check, the brush and the stroke are built once per size
 * ([drawWithCache]) and the animated values are read only while drawing.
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

/** Held as states so that only drawing reads them. */
private class IndicatorMotion(
    /** In degrees. */
    val rotation: State<Float>,
    val arcAlpha: State<Float>,
    val checkAlpha: State<Float>
)

private class IndicatorShapes(
    val brush: Brush,
    val stroke: Stroke,
    val center: Offset,
    val arcTopLeft: Offset,
    val arcSize: Size,
    val check: Path,
    val checkColor: Color
)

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

private fun checkPath(
    center: Offset,
    radius: Float
): Path = Path().apply {
    moveTo(center.x - radius * 0.6f, center.y)
    lineTo(center.x - radius * 0.15f, center.y + radius * 0.4f)
    lineTo(center.x + radius * 0.6f, center.y - radius * 0.5f)
}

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