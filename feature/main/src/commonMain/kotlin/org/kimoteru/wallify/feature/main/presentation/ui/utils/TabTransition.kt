package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.isEnter
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import kotlin.math.abs
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.main.presentation.components.toTab

/** How far the wave carries the screens away from the place of the press: only outwards, or their edges would show. */
private const val PUSH_SHARE = 0.08f

/** How far ahead of the new screen its echo goes over the old one. */
private const val ECHO_SCALE = 1.12f

/** Where the user has pressed last: a new tab opens from there, be it the dock, the rail or a card of a screen. */
internal class LastPress {

    /** The place of the press in the navigation; `null` while nothing has been pressed. */
    var position: Offset? = null
}

/** Writes every press into [press]; the presses are only watched, not taken from the content. */
internal fun Modifier.remembersPress(press: LastPress): Modifier = pointerInput(press) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press) press.position = event.changes.first().position
        }
    }
}

/**
 * The new tab opens from the [press] in the outline of its icon ([revealShape]) over the old one, which gives way
 * outwards. A clip and not a fade: the dock blurs a screen without the alpha of the layers around it.
 */
@Composable
internal fun rememberTabTransition(press: LastPress): StackAnimation<Any, Child> {
    val appColor = AppTheme.color
    val appMotion = AppTheme.motion
    val appBorderWidth = AppTheme.borderWidth
    val appDurationAnim = AppTheme.durationAnim

    val rim = Rim(color = appColor.basic.button.primary, width = appBorderWidth.large)
    val durationMillis = if (appMotion.isEnabledTransitions) appDurationAnim.medium else 0

    return remember(press, rim, durationMillis) { tabAnimation(press, rim, durationMillis) }
}

/** The animation of the stack: the screen that comes is revealed, the one that leaves is pushed away. */
private fun tabAnimation(
    press: LastPress,
    rim: Rim,
    durationMillis: Int
): StackAnimation<Any, Child> = stackAnimation { child ->
    stackAnimator(tween(durationMillis, easing = FastOutSlowInEasing)) { factor, direction, content ->
        val progress = rememberUpdatedState(1f - abs(factor))

        // Remembered for the way in and the way out apart: each has its own press and its own shape.
        val modifier = remember(direction) {
            if (direction.isEnter) {
                val reveal = Reveal(shape = child.instance.toTab().revealShape(), origin = press.position, rim = rim)
                Modifier.zIndex(1f).revealed(reveal, progress)
            } else {
                Modifier.pushedFrom(press.position, progress)
            }
        }

        content(modifier)
    }
}

/** The line along the outline of an opening screen. */
private data class Rim(
    /** The accent color of the theme. */
    val color: Color,
    /** The thickness of the line. */
    val width: Dp
)

/** How one new screen opens. */
private class Reveal(
    /** The outline the screen is cut by. */
    val shape: RevealShape,
    /** The press the outline grows from; `null` when the tab was not changed by a press. */
    val origin: Offset?,
    /** The line drawn along the outline. */
    val rim: Rim
)

/** Opens the screen in the growing outline and brings it closer to its place. */
private fun Modifier.revealed(reveal: Reveal, progress: State<Float>): Modifier =
    clippedByOutline(reveal, progress)
        .scaledFrom(reveal.origin) { 1f + PUSH_SHARE * (1f - progress.value) }

/** Cuts the screen by the outline. [progress] is read only while drawing, so a frame composes nothing. */
private fun Modifier.clippedByOutline(reveal: Reveal, progress: State<Float>): Modifier =
    drawWithCache {
        val path = Path()
        val stroke = Stroke(width = reveal.rim.width.toPx())
        val origin = reveal.origin ?: size.dockPlace

        onDrawWithContent {
            val shown = progress.value

            // An open screen is drawn as is.
            if (shown >= 1f) {
                drawContent()
            } else {
                reveal.shape.writeTo(path = path, progress = shown, size = size, origin = origin)
                clipPath(path) { this@onDrawWithContent.drawContent() }
                drawRim(path = path, stroke = stroke, color = reveal.rim.color.withAlpha(1f - shown), origin = origin)
            }
        }
    }

/** Draws the outline and its fainter echo over the screen that leaves. */
private fun ContentDrawScope.drawRim(
    path: Path,
    stroke: Stroke,
    color: Color,
    origin: Offset
) {
    drawPath(path = path, color = color, style = stroke)
    scale(scale = ECHO_SCALE, pivot = origin) {
        drawPath(path = path, color = color.withAlpha(color.alpha / 2), style = stroke)
    }
}

/** Grows the leaving screen away from the press; on the way out the progress goes from one to zero. */
private fun Modifier.pushedFrom(origin: Offset?, progress: State<Float>): Modifier =
    scaledFrom(origin) { 1f + PUSH_SHARE * (1f - progress.value) }

/** Scales the layer around [origin]; [scale] is read only when the layer is updated. */
private fun Modifier.scaledFrom(origin: Offset?, scale: () -> Float): Modifier = graphicsLayer {
    val pivot = origin ?: size.dockPlace

    scaleX = scale()
    scaleY = scale()
    transformOrigin = TransformOrigin(
        pivotFractionX = pivot.x / size.width,
        pivotFractionY = pivot.y / size.height
    )
}

/** Where the dock is: used when nothing has been pressed yet, the tab was changed from the keyboard. */
private val Size.dockPlace: Offset
    get() = Offset(x = width / 2, y = height)