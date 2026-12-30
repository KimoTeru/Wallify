package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** How many blades the shutter has. */
private const val BLADES = 6

/** Turn after which the shutter looks the same, so a loop of the rotation has no seam. */
internal const val SHUTTER_SYMMETRY_DEGREES = 360f / BLADES

/** Turn of the shutter over a pull to the threshold: two of its blades. */
private const val PULL_ROTATION = SHUTTER_SYMMETRY_DEGREES * 2

/** The shutter "clicks" to this size at the point where letting go asks for a refresh. */
private const val ARMED_SCALE = 1.2f

/** The radius of the hole of a closed shutter, as a share of the whole. */
private const val CLOSED_RADIUS = 0.12f

/** The radius of the hole of an open shutter. */
private const val OPEN_RADIUS = 0.72f

/**
 * Shutter of a lens: six blades around a hole. [openness] (0…1) is the size of the hole, [rotationDegrees] turns the
 * blades. Both are read only while drawing, and the paths are built again in place, so a moving shutter composes,
 * measures and allocates nothing.
 */
@Composable
internal fun Shutter(
    modifier: Modifier = Modifier,
    openness: () -> Float,
    rotationDegrees: () -> Float
) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    val color = appColor.basic.primary
    val strokeWidth = appSize.progressIndicator.strokeWidthSmall

    Spacer(
        modifier = modifier
            .size(appSize.refreshIndicator.size)
            .drawWithCache {
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
                val radius = (size.minDimension - stroke.width) / 2
                val blades = Path().apply { fillType = PathFillType.EvenOdd }
                val edges = Path()

                onDrawBehind {
                    val holeShare = CLOSED_RADIUS + (OPEN_RADIUS - CLOSED_RADIUS) * openness().coerceIn(0f, 1f)
                    buildShutter(blades, edges, center, radius, holeRadius = radius * holeShare)

                    rotate(rotationDegrees()) {
                        drawPath(path = blades, color = color, alpha = appAlpha.small)
                        drawPath(path = edges, color = color, style = stroke)
                        drawCircle(color = color, radius = radius, style = stroke)
                    }
                }
            }
    )
}

/** The blades of an indicator: led by [fraction] while pulled, turning on their own while [isRunning]. */
@Composable
internal fun MovingShutter(
    fraction: () -> Float,
    isArmed: Boolean,
    isRunning: Boolean
) {
    val appDuration = AppTheme.durationAnim

    // A running transition redraws every frame, so it exists only while something loads.
    val loop = if (isRunning) rememberShutterLoop(appDuration.largeExtra) else null
    val scale = animateFloatAsState(
        targetValue = if (isArmed) ARMED_SCALE else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "shutterClick"
    )

    Shutter(
        modifier = Modifier.graphicsLayer {
            val shown = fraction().coerceIn(0f, 1f)
            alpha = shown
            scaleX = scale.value * shown
            scaleY = scale.value * shown
        },
        openness = { loop?.let { breath(it.value) } ?: fraction() },
        rotationDegrees = { loop?.let { it.value * SHUTTER_SYMMETRY_DEGREES * 2 } ?: (fraction() * PULL_ROTATION) }
    )
}

/** Open at both ends of the loop, where the pull has left the blades, and almost closed in the middle. */
private fun breath(progress: Float): Float = (0.55f + 0.45f * cos(2 * PI * progress)).toFloat()

/** The progress of the endless motion of a running shutter, from 0 to 1 every [durationMillis]. */
@Composable
private fun rememberShutterLoop(durationMillis: Int): State<Float> =
    rememberInfiniteTransition(label = "shutterLoop").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shutterLoopProgress"
    )

/**
 * [blades] is the disc without the hexagonal hole; [edges] are the sides of the hole, each drawn on past its corner to
 * the rim: that is what makes blades of a plain hexagon.
 */
private fun buildShutter(blades: Path, edges: Path, center: Offset, radius: Float, holeRadius: Float) {
    blades.rewind()
    edges.rewind()

    blades.addOval(Rect(center = center, radius = radius))

    // A side of a hexagon is as long as its radius; the rest of the way to the rim comes from the circle equation.
    val reach = (holeRadius + sqrt(4 * radius * radius - 3 * holeRadius * holeRadius)) / 2

    repeat(BLADES) { index ->
        val corner = center + polar(holeRadius, index)
        val direction = polar(1f, index + 2)

        if (index == 0) blades.moveTo(corner.x, corner.y) else blades.lineTo(corner.x, corner.y)
        edges.moveTo(corner.x, corner.y)
        edges.lineTo(corner.x + direction.x * reach, corner.y + direction.y * reach)
    }

    blades.close()
}

/** Point at [radius] in the direction of the [step]-th corner. */
private fun polar(radius: Float, step: Int): Offset {
    val angle = 2 * PI / BLADES * step
    return Offset(x = (radius * cos(angle)).toFloat(), y = (radius * sin(angle)).toFloat())
}