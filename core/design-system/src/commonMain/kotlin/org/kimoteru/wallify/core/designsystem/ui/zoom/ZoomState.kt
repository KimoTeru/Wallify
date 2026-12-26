package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.math.abs
import kotlin.math.sign

/**
 * How much an image is enlarged and where it is moved. The [content] (the image) stands in the middle of the
 * [viewport] (its place on the screen); the modifiers of `Zoom.kt` measure both. The point under the fingers or the
 * mouse stays under them, and the image cannot be dragged away: only the part that does not fit goes past the edge.
 *
 * With [isFraming] the image covers its place and is larger than it from the start, and the user chooses the part that
 * is seen ([visiblePart]). Such an image is dragged at its own size too, made smaller until the whole of it is seen,
 * and led past the edge. It sticks to the edge for a while first, so a strip does not open by accident.
 */
@Stable
class ZoomState(internal val isFraming: Boolean = false) {

    var scale by mutableFloatStateOf(1f)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    /** Where the fingers have led the framed image: what is drawn lags behind them at the edges. */
    private var ledScale = 1f
    private var ledOffset = Offset.Zero

    internal var viewport = Size.Zero
    internal var content = Size.Zero

    /** A framed image gets smaller until the whole of it is seen, any other one stays at its own size. */
    internal val minScale: Float
        get() = when {
            !isFraming || viewport.isEmpty() || content.isEmpty() -> 1f
            else -> minOf(viewport.width / content.width, viewport.height / content.height).coerceAtMost(1f)
        }

    val isZoomed: Boolean
        get() = scale > 1f

    /** [centroid] is the point of the viewport the image grows from, [pan] is how far it was dragged. */
    fun transform(centroid: Offset, zoom: Float, pan: Offset) {
        if (isFraming) {
            lead(centroid, ledScale * zoom, pan)
            return
        }

        val newScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
        val focus = centroid - viewport.center

        offset = limited(offset = focus - (focus - offset) * (newScale / scale) + pan, scale = newScale)
        scale = newScale
    }

    /** [fingers] is the scale the fingers ask for. */
    private fun lead(centroid: Offset, fingers: Float, pan: Offset) {
        if (viewport.isEmpty() || content.isEmpty()) return

        ledScale = fingers.coerceIn(minScale * STICKY_SCALE, MAX_SCALE)

        val newScale = when {
            ledScale >= 1f -> ledScale
            else -> (ledScale / STICKY_SCALE).coerceIn(minScale, 1f)
        }
        val focus = centroid - viewport.center
        val led = focus - (focus - ledOffset) * (newScale / scale) + pan
        val rest = Offset(
            x = abs(content.width * newScale - viewport.width) / 2,
            y = abs(content.height * newScale - viewport.height) / 2
        )

        scale = newScale
        ledOffset = Offset(
            x = led.x.within(rest.x + viewport.width * (STICKY_SHARE + PAST_EDGE_SHARE)),
            y = led.y.within(rest.y + viewport.height * (STICKY_SHARE + PAST_EDGE_SHARE))
        )
        offset = Offset(
            x = ledOffset.x.sticky(edge = rest.x, width = viewport.width * STICKY_SHARE),
            y = ledOffset.y.sticky(edge = rest.y, width = viewport.height * STICKY_SHARE)
        )
    }

    private fun Float.within(limit: Float): Float = coerceIn(-limit, limit)

    /** Past the [edge] nothing moves for [width], then the image goes on from the edge without a jump. */
    private fun Float.sticky(edge: Float, width: Float): Float = when {
        abs(this) <= edge -> this
        else -> sign(this) * (edge + (abs(this) - edge - width).coerceAtLeast(0f))
    }

    suspend fun animateScaleTo(
        target: Float,
        centroid: Offset = viewport.center,
        animationSpec: AnimationSpec<Float>
    ) {
        animate(initialValue = scale, targetValue = target, animationSpec = animationSpec) { value, _ ->
            if (isFraming) {
                lead(centroid = centroid, fingers = if (value < 1f) value * STICKY_SCALE else value, pan = Offset.Zero)
            } else {
                transform(centroid = centroid, zoom = value / scale, pan = Offset.Zero)
            }
        }
    }

    /** Goes on from where [other] is: the same image in a place of the same size. */
    fun continueFrom(other: ZoomState) {
        viewport = other.viewport
        content = other.content
        scale = other.scale
        offset = other.offset
        ledScale = other.ledScale
        ledOffset = other.ledOffset
    }

    /** The framed image leaves a part of its place empty. */
    val hasGap: Boolean
        get() = visiblePart().run { minOf(left, top) < -ROUNDING || maxOf(right, bottom) > 1f + ROUNDING }

    /** What is seen of the image, in shares of its width and height. Past its edges they are below 0 and above 1. */
    fun visiblePart(): Rect {
        if (viewport.isEmpty() || content.isEmpty()) return Rect(0f, 0f, 1f, 1f)

        val drawn = content * scale
        val left = ((drawn.width - viewport.width) / 2 - offset.x) / drawn.width
        val top = ((drawn.height - viewport.height) / 2 - offset.y) / drawn.height

        return Rect(
            left = left,
            top = top,
            right = left + viewport.width / drawn.width,
            bottom = top + viewport.height / drawn.height
        )
    }

    private fun limited(offset: Offset, scale: Float): Offset {
        if (scale == 1f) return Offset.Zero

        val limitX = ((content.width * scale - viewport.width) / 2).coerceAtLeast(0f)
        val limitY = ((content.height * scale - viewport.height) / 2).coerceAtLeast(0f)
        return Offset(x = offset.x.coerceIn(-limitX, limitX), y = offset.y.coerceIn(-limitY, limitY))
    }

    companion object {
        const val MAX_SCALE = 5f

        private const val ROUNDING = 0.001f

        /** A framed image shrinks only after the fingers have come this much closer. */
        private const val STICKY_SCALE = 0.9f

        /** Shares of the viewport: how far the fingers go before the edge opens, and how far it may open. */
        private const val STICKY_SHARE = 0.08f
        private const val PAST_EDGE_SHARE = 0.35f

        /** Scale of a double tap. */
        internal const val TAP_SCALE = 2.5f
    }
}