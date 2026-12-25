package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center

/**
 * How much an image is enlarged and where it is moved. The [content] (the image) stands in the middle of the
 * [viewport] (its place on the screen); the modifiers of `Zoom.kt` measure both. The point under the fingers or the
 * mouse stays under them, and the image cannot be dragged away: only the part that does not fit goes past the edge.
 */
@Stable
class ZoomState {

    var scale by mutableFloatStateOf(1f)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    internal var viewport = Size.Zero
    internal var content = Size.Zero

    val isZoomed: Boolean
        get() = scale > 1f

    /** [centroid] is the point of the viewport the image grows from, [pan] is how far it was dragged. */
    fun transform(centroid: Offset, zoom: Float, pan: Offset) {
        val newScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
        val focus = centroid - viewport.center

        offset = limited(offset = focus - (focus - offset) * (newScale / scale) + pan, scale = newScale)
        scale = newScale
    }

    suspend fun animateScaleTo(
        target: Float,
        centroid: Offset = viewport.center,
        animationSpec: AnimationSpec<Float>
    ) {
        animate(initialValue = scale, targetValue = target, animationSpec = animationSpec) { value, _ ->
            transform(centroid = centroid, zoom = value / scale, pan = Offset.Zero)
        }
    }

    private fun limited(offset: Offset, scale: Float): Offset {
        if (scale == 1f) return Offset.Zero

        val limitX = ((content.width * scale - viewport.width) / 2).coerceAtLeast(0f)
        val limitY = ((content.height * scale - viewport.height) / 2).coerceAtLeast(0f)
        return Offset(x = offset.x.coerceIn(-limitX, limitX), y = offset.y.coerceIn(-limitY, limitY))
    }

    companion object {
        const val MAX_SCALE = 5f

        /** Scale of a double tap. */
        internal const val TAP_SCALE = 2.5f
    }
}