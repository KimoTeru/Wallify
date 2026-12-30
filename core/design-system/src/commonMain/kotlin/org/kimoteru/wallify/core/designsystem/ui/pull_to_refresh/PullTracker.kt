package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import kotlin.math.max
import kotlin.math.min

private const val DAMPING = 0.5f

private const val MAX_FRACTION = 1.5f

internal class PullTracker(
    private val thresholdPx: Float,
    val isReleasedOnIdle: Boolean,
    val idleMillis: Long
) {
    /** In pixels of the gesture, before [DAMPING]. */
    var distance: Float = 0f
        private set

    private var lastScrollAt = 0L

    /** In thresholds: 1 is where a release asks for a refresh. */
    val fraction: Float get() = distance * DAMPING / thresholdPx

    fun pull(delta: Float, nowMillis: Long): Float {
        distance = min(distance + delta, MAX_FRACTION * thresholdPx / DAMPING)
        lastScrollAt = nowMillis
        return delta
    }

    fun retract(delta: Float, nowMillis: Long): Float {
        val taken = max(delta, -distance)
        distance += taken
        lastScrollAt = nowMillis
        return taken
    }

    fun release(): Boolean = fraction >= 1f

    fun settle(fraction: Float) {
        distance = fraction * thresholdPx / DAMPING
    }

    fun isIdle(nowMillis: Long): Boolean = isReleasedOnIdle && distance > 0f && nowMillis - lastScrollAt >= idleMillis
}