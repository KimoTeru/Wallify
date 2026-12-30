package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab

/** On a screen of 4K a side of the outline is still too short to be seen as a straight one. */
private const val OUTLINE_POINTS = 180

/** A whole circle in radians, for walking around the outline. */
private const val FULL_TURN = 2 * PI.toFloat()

/**
 * The outline a screen opens in: a circle with [lobes] waves on it, as deep as the share [depth] of its radius. While
 * it grows, it turns by [turn] radians and straightens into a circle that covers the screen.
 */
@Immutable
internal data class RevealShape(
    /** How many waves the outline has. */
    private val lobes: Int,
    /** The height of a wave as a share of the radius. */
    private val depth: Float,
    /** How far the outline turns while it grows, in radians. */
    private val turn: Float
) {
    /** Distance from [origin] to the outline in the direction of [angle]; [progress] is 0…1. */
    fun radius(angle: Float, progress: Float, size: Size, origin: Offset): Float {
        val reach = hypot(
            x = max(abs(origin.x), abs(size.width - origin.x)),
            y = max(abs(origin.y), abs(size.height - origin.y))
        )
        val wave = depth * (1f - progress * progress) * cos(lobes * (angle - turn * progress))

        return reach * progress * (1f + wave)
    }

    /** Writes the outline into [path], which is used again on every frame. */
    fun writeTo(path: Path, progress: Float, size: Size, origin: Offset) {
        path.rewind()

        repeat(OUTLINE_POINTS) { index ->
            val angle = FULL_TURN * index / OUTLINE_POINTS
            val radius = radius(angle, progress, size, origin)
            val x = origin.x + radius * cos(angle)
            val y = origin.y + radius * sin(angle)

            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        path.close()
    }
}

/** Every tab opens in the outline of its own icon, the random photos in a new one each time. */
internal fun Tab.revealShape(): RevealShape = when (this) {
    Tab.Feed -> RevealShape(lobes = 4, depth = 0.12f, turn = 0.8f)
    Tab.Topics -> RevealShape(lobes = 4, depth = 0.4f, turn = -0.8f)
    Tab.Collections -> RevealShape(lobes = 3, depth = 0.25f, turn = 1f)
    Tab.Random -> RevealShape(
        lobes = Random.nextInt(from = 3, until = 10),
        depth = 0.1f + Random.nextFloat() * 0.25f,
        turn = Random.nextFloat() * 2f - 1f
    )
    Tab.Studio -> RevealShape(lobes = 6, depth = 0.14f, turn = 1.2f)
    Tab.Settings -> RevealShape(lobes = 10, depth = 0.12f, turn = 1.2f)
}