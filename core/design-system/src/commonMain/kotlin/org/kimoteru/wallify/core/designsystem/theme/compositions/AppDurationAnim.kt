package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

data class AppDurationAnim(
    val smallExtra: Int = 200,
    val small: Int = 300,
    val medium: Int = 500,
    val large: Int = 1000,
    val largeExtra: Int = 2000
) {
    /**
     * The transitions [factor] times as long, none at all for zero. [large] and [largeExtra] stay: they are the pace of
     * endless animations (a loader, a shimmer), not a wait for the user.
     */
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