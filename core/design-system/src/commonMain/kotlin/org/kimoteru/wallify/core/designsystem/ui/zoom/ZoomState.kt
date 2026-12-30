package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.math.abs

/**
 * How much an image is enlarged and where it is moved. The [content] (the image) stands in the middle of the
 * [viewport] (its place on the screen); the modifiers of `Zoom.kt` measure both. The point under the fingers or the
 * mouse stays under them, and the image cannot be dragged away: only the part that does not fit goes past the edge.
 *
 * With [isFraming] the image covers its place and is larger than it from the start, and the user chooses the part that
 * is seen ([visiblePart]). Such an image is dragged at its own size too. Made smaller or led down, it opens a place
 * over itself, for the clock of a screen, and stays at the sides and at the bottom. It sticks to the upper edge for a
 * while first, so a strip does not open by accident.
 */
@Stable
class ZoomState(internal val isFraming: Boolean = false) {

    /** How many times the image is drawn larger than at rest; below one only for a framed image. */
    var scale by mutableFloatStateOf(1f)
        private set

    /** How far the image is moved, in pixels of [content] as it is measured now. */
    private var shift by mutableStateOf(Offset.Zero)

    /** Where the image is drawn from the middle of its place. An enlarged one never leaves its edges. */
    val offset: Offset
        get() = if (isFraming) shift else limited(offset = shift, scale = scale)

    /** Where the fingers have led the framed image: what is drawn lags behind them at the edges. */
    private var ledScale = 1f

    /** Where the fingers have moved the framed image to, before it is held at the edges. */
    private var ledOffset = Offset.Zero

    /** States too: [hasGap] asked for before the measurement would otherwise never be counted again. */
    internal var viewport by mutableStateOf(Size.Zero)

    /** The measured size of the image, kept behind [content]. */
    private var measuredContent by mutableStateOf(Size.Zero)

    /** The size of the image. On a new one the shifts grow with it, so the same part of the image stays chosen. */
    internal var content: Size
        get() = measuredContent
        set(value) {
            shift = shift.keptFor(from = measuredContent, to = value)
            ledOffset = ledOffset.keptFor(from = measuredContent, to = value)
            measuredContent = value
        }

    /** A place may be opened over a framed image. Without it the image always covers its place up to the upper edge. */
    var hasRoomOver by mutableStateOf(true)

    /**
     * A framed image gets smaller until it is as wide as its place, any other one stays at its own size. In a wide
     * place an upright image would be only a strip of itself then, so there it gets smaller until all of it is seen.
     */
    internal val minScale: Float
        get() {
            val canShrink = isFraming && !viewport.isEmpty() && !content.isEmpty()

            return if (canShrink) framedMinScale() else 1f
        }

    /** [minScale] of a framed image whose place and size are measured. */
    private fun framedMinScale(): Float {
        val asWide = if (hasRoomOver) viewport.width / content.width else 1f
        val asHigh = viewport.height / content.height

        return (if (viewport.width > viewport.height) minOf(asWide, asHigh) else asWide).coerceAtMost(1f)
    }

    /** Both the place and the image are measured, so shares of them can be counted. */
    private val isMeasured: Boolean
        get() = !viewport.isEmpty() && !content.isEmpty()

    /** The image is enlarged, so a drag moves it and not what is around it. */
    val isZoomed: Boolean
        get() = scale > 1f

    /** [centroid] is the point of the viewport the image grows from, [pan] is how far it was dragged. */
    fun transform(centroid: Offset, zoom: Float, pan: Offset) {
        if (isFraming) {
            lead(centroid, ledScale * zoom, pan)
        } else {
            val newScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
            val focus = centroid - viewport.center

            shift = limited(offset = focus - (focus - offset) * (newScale / scale) + pan, scale = newScale)
            scale = newScale
        }
    }

    /** [fingers] is the scale the fingers ask for. */
    private fun lead(centroid: Offset, fingers: Float, pan: Offset) {
        if (isMeasured) leadMeasured(centroid, fingers, pan)
    }

    /** [lead] of an image whose place and size are known. */
    private fun leadMeasured(centroid: Offset, fingers: Float, pan: Offset) {
        ledScale = fingers.coerceIn(minScale * STICKY_SCALE, MAX_SCALE)

        val newScale = when {
            ledScale >= 1f -> ledScale
            else -> (ledScale / STICKY_SCALE).coerceIn(minScale, 1f)
        }
        val focus = centroid - viewport.center
        val led = focus - (focus - ledOffset) * (newScale / scale) + pan
        val sides = abs(content.width * newScale - viewport.width) / 2
        val spareHeight = content.height * newScale - viewport.height
        // Here the upper edge of the image is at the upper edge of its place, or, when it is lower than the place,
        // the lower one is at the lower edge.
        val down = abs(spareHeight) / 2
        val sticky = viewport.height * STICKY_SHARE
        // The more free place there is over a small image already, the less it is led down, or it would leave.
        val room = (viewport.height * ROOM_OVER_SHARE - (-spareHeight).coerceAtLeast(0f)).coerceAtLeast(0f)
        val lowest = if (hasRoomOver) down + sticky + room else down

        scale = newScale
        ledOffset = Offset(
            x = led.x.coerceIn(-sides, sides),
            y = led.y.coerceIn(-spareHeight / 2, lowest)
        )
        shift = ledOffset.copy(y = ledOffset.y.sticky(edge = down, width = sticky))
    }

    /** Past the [edge] nothing moves for [width], then the image goes on from the edge without a jump. */
    private fun Float.sticky(edge: Float, width: Float): Float =
        if (this <= edge) this else edge + (this - edge - width).coerceAtLeast(0f)

    /** Changes the scale smoothly to [target], growing from [centroid]. */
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
        measuredContent = other.content
        scale = other.scale
        shift = other.shift
        ledScale = other.ledScale
        ledOffset = other.ledOffset
    }

    /** What [Saver] keeps of the frame: the order is the one [restored] reads. */
    private fun saved(): List<Any> {
        val share = shift.keptFor(from = content, to = Whole)
        val ledShare = ledOffset.keptFor(from = content, to = Whole)

        return listOf(isFraming, scale, ledScale, share.x, share.y, ledShare.x, ledShare.y)
    }

    /** The framed image leaves a part of its place empty. */
    val hasGap: Boolean
        get() = visiblePart().run { minOf(left, top) < -ROUNDING || maxOf(right, bottom) > 1f + ROUNDING }

    /** What is seen of the image, in shares of its width and height. Past its edges they are below 0 and above 1. */
    fun visiblePart(): Rect = if (isMeasured) measuredVisiblePart() else Rect(0f, 0f, 1f, 1f)

    /** [visiblePart] of an image whose place and size are known. */
    private fun measuredVisiblePart(): Rect {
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

    /** [offset] held back so that an image of [scale] does not leave the edges of its place. */
    private fun limited(offset: Offset, scale: Float): Offset =
        if (scale == 1f) Offset.Zero else insideEdges(offset, scale)

    /** [limited] of an enlarged image. */
    private fun insideEdges(offset: Offset, scale: Float): Offset {
        val limitX = ((content.width * scale - viewport.width) / 2).coerceAtLeast(0f)
        val limitY = ((content.height * scale - viewport.height) / 2).coerceAtLeast(0f)
        return Offset(x = offset.x.coerceIn(-limitX, limitX), y = offset.y.coerceIn(-limitY, limitY))
    }

    companion object {
        /**
         * Keeps a frame through the recreation of the screen. The shifts are saved in shares of the image: it is
         * measured anew afterwards, maybe at another size.
         */
        val Saver: Saver<ZoomState, Any> = listSaver<ZoomState, Any>(
            save = { state -> state.saved() },
            restore = { values -> restored(values) }
        )

        /** The size of an image in its own shares, until a restored one is measured. */
        private val Whole = Size(1f, 1f)

        /** Builds the state back from the [values] of [saved]. */
        private fun restored(values: List<Any>): ZoomState {
            val (scale, ledScale) = values.subList(1, 3).map { value -> value as Float }
            val (x, y, ledX, ledY) = values.subList(3, 7).map { value -> value as Float }

            return ZoomState(isFraming = values.first() as Boolean).also { state ->
                state.measuredContent = Whole
                state.scale = scale
                state.ledScale = ledScale
                state.shift = Offset(x, y)
                state.ledOffset = Offset(ledX, ledY)
            }
        }

        /** The largest enlargement of an image. */
        const val MAX_SCALE = 5f

        /** How far past an edge a share may be and still count as inside: the error of float arithmetic. */
        private const val ROUNDING = 0.001f

        /** A framed image shrinks only after the fingers have come this much closer. */
        private const val STICKY_SCALE = 0.9f

        /** Share of the height the fingers go before the upper edge opens. */
        private const val STICKY_SHARE = 0.08f

        /** Share of the height the upper edge may open by at most. */
        private const val ROOM_OVER_SHARE = 0.35f

        /** Scale of a double tap. */
        internal const val TAP_SCALE = 2.5f
    }
}

/** The shift that shows the same part of an image once its size [from] has become [to]. */
private fun Offset.keptFor(from: Size, to: Size): Offset =
    if (from.isEmpty() || to.isEmpty()) this else Offset(x * to.width / from.width, y * to.height / from.height)