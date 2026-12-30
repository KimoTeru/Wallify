package org.kimoteru.wallify.core.designsystem.ui.shimmer

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.toSize
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** A pass of the light and a rest after it: without the rest the light looks nervous. */
private const val PERIOD_MILLIS = 2600L

private const val PASS_SHARE = 0.9f

private const val LIGHT_SHARE = 1.1f

private val Direction = Offset(x = 0.88f, y = 0.47f)

private const val LIGHT_ALPHA = 0.28f

/** So many colors make the edges of the light melt: with three of them the middle of a gradient is seen as a line. */
private const val LIGHT_STEPS = 16

/** More than one, so the light does not begin at once, but less than two: the outer colors would not be seen. */
private const val EDGE_SOFTNESS = 1.4f

/**
 * One light goes over the window, not over each placeholder, so a mosaic shines as a whole, and a later placeholder
 * joins in step by the clock of the frames. The moment is read only while drawing, nothing is composed again.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.color.glass.elevated,
    shape: Shape = RoundedCornerShape(AppTheme.corner.small),
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    val appGradient = AppTheme.gradient
    val appDurationAnim = AppTheme.durationAnim

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .applyIf(appDurationAnim.small > 0) { then(ShimmerElement(appGradient.mark.map { it.first() })) },
        content = { content?.invoke(this) }
    )
}

/** [moment] of the period and the returned way of the light are both 0…1. */
internal fun shimmerWay(moment: Float): Float = EaseInOutSine.transform((moment / PASS_SHARE).coerceAtMost(1f))

internal fun lightColors(colors: List<Color>): List<Color> = List(LIGHT_STEPS + 1) { step ->
    val place = step.toFloat() / LIGHT_STEPS
    val along = place * colors.lastIndex
    val index = along.toInt().coerceAtMost(colors.lastIndex - 1)
    val seen = sin(PI.toFloat() * place).coerceAtLeast(0f).pow(EDGE_SOFTNESS)

    lerp(colors[index], colors[index + 1], along - index).copy(alpha = LIGHT_ALPHA * seen)
}

private data class ShimmerElement(private val colors: List<Color>) : ModifierNodeElement<ShimmerNode>() {

    override fun create() = ShimmerNode(colors)

    override fun update(node: ShimmerNode) = node.update(colors)

    override fun InspectorInfo.inspectableProperties() {
        name = "shimmer"
    }
}

private class ShimmerNode(private var colors: List<Color>) :
    Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {

    private var way by mutableFloatStateOf(0f)

    private var light: Brush? = null

    private var lightWidth = 0f

    override fun onAttach() {
        coroutineScope.launch {
            while (true) {
                withInfiniteAnimationFrameMillis { time ->
                    way = shimmerWay((time % PERIOD_MILLIS).toFloat() / PERIOD_MILLIS)
                }
            }
        }
    }

    fun update(colors: List<Color>) {
        this.colors = colors
        light = null
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val isLightOnWay = way > 0f && way < 1f

        if (isLightOnWay) drawLight()
    }

    private fun ContentDrawScope.drawLight() {
        val window = currentValueOf(LocalWindowInfo).containerSize.toSize()
        val distance = window.width * Direction.x + window.height * Direction.y
        val width = distance * LIGHT_SHARE
        val place = requireLayoutCoordinates().positionInRoot()
        // Where the light begins along its way, seen from this box.
        val start = (distance + width) * way - width - (place.x * Direction.x + place.y * Direction.y)
        val isLightOnBox = start < size.width * Direction.x + size.height * Direction.y && start + width > 0f

        if (isLightOnBox) {
            val shift = Direction * start
            // The brush moves with the canvas, the rectangle stays on the box: the gradient is made only once.
            translate(left = shift.x, top = shift.y) {
                drawRect(brush = lightOf(width), topLeft = -shift, size = size)
            }
        }
    }

    private fun lightOf(width: Float): Brush = light?.takeIf { lightWidth == width }
        ?: Brush.linearGradient(colors = lightColors(colors), start = Offset.Zero, end = Direction * width)
            .also { made ->
                light = made
                lightWidth = width
            }
}