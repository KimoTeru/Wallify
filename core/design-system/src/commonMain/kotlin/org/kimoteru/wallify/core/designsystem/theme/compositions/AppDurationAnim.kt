package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

/** Durations in milliseconds. */
data class AppDurationAnim(
    val smallExtra: Int = 200,
    val small: Int = 300,
    val medium: Int = 500,
    val large: Int = 1000,
    val largeExtra: Int = 2000
) {
    /** [large] and [largeExtra] stay: they are the pace of endless animations (a loader, a shimmer), not a wait. */
    fun scaled(factor: Float): AppDurationAnim = when (factor) {
        1f -> this
        0f -> AnimOff
        else -> copy(
            smallExtra = (smallExtra * factor).roundToInt(),
            small = (small * factor).roundToInt(),
            medium = (medium * factor).roundToInt()
        )
    }

    companion object {
        val AnimOff = AppDurationAnim(
            smallExtra = 0,
            small = 0,
            medium = 0
        )
    }
}

val LocalDurationAnim = staticCompositionLocalOf { AppDurationAnim() }