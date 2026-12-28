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
    var position: Offset? = null
}

/** The presses are only watched, not taken from the content. */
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
    val appBorderWidth = AppTheme.borderWidth
    val appColor = AppTheme.color
    val appDurationAnim = AppTheme.durationAnim
    val appMotion = AppTheme.motion

    val rim = appColor.basic.button.primary
    val durationMillis = if (appMotion.transitions) appDurationAnim.medium else 0

    return remember(press, rim, appBorderWidth, durationMillis) {
        stackAnimation { child ->
            stackAnimator(tween(durationMillis, easing = FastOutSlowInEasing)) { factor, direction, content ->
                val progress = rememberUpdatedState(1f - abs(factor))

                // Remembered for the way in and the way out apart: each has its own press and its own shape.
                val modifier = remember(direction) {
                    if (direction.isEnter) {
                        val reveal = Reveal(
                            shape = child.instance.toTab().revealShape(),
                            origin = press.position,
                            rim = rim,
                            rimWidth = appBorderWidth.large
                        )
                        Modifier.zIndex(1f).revealed(reveal, progress)
                    } else {
                        Modifier.pushedFrom(press.position, progress)
                    }
                }

                content(modifier)
            }
        }
    }
}

private class Reveal(
    val shape: RevealShape,
    val origin: Offset?,
    val rim: Color,
    val rimWidth: Dp
)

/** Read only while drawing, so a frame composes nothing; an open screen is drawn as is. */
private fun Modifier.revealed(reveal: Reveal, progress: State<Float>): Modifier = this
    .drawWithCache {
        val path = Path()
        val stroke = Stroke(width = reveal.rimWidth.toPx())
        val origin = reveal.origin ?: size.dockPlace

        onDrawWithContent {
            val shown = progress.value

            if (shown >= 1f) {
                drawContent()
                return@onDrawWithContent
            }

            reveal.shape.writeTo(path = path, progress = shown, size = size, origin = origin)
            clipPath(path) { this@onDrawWithContent.drawContent() }

            val rim = reveal.rim.withAlpha(1f - shown)
            drawPath(path = path, color = rim, style = stroke)
            scale(scale = ECHO_SCALE, pivot = origin) {
                drawPath(path = path, color = rim.withAlpha((1f - shown) / 2), style = stroke)
            }
        }
    }
    .scaledFrom(reveal.origin) { 1f + PUSH_SHARE * (1f - progress.value) }

/** On the way out the progress goes from one to zero. */
private fun Modifier.pushedFrom(origin: Offset?, progress: State<Float>): Modifier =
    scaledFrom(origin) { 1f + PUSH_SHARE * (1f - progress.value) }

private fun Modifier.scaledFrom(origin: Offset?, scale: () -> Float): Modifier = graphicsLayer {
    val pivot = origin ?: size.dockPlace

    scaleX = scale()
    scaleY = scale()
    transformOrigin = TransformOrigin(
        pivotFractionX = pivot.x / size.width,
        pivotFractionY = pivot.y / size.height
    )
}

/** Nothing has been pressed yet: the tab was changed from the keyboard. */
private val Size.dockPlace: Offset
    get() = Offset(x = width / 2, y = height)