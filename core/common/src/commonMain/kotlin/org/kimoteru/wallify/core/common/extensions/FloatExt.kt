package org.kimoteru.wallify.core.common.extensions

/** One and a half times the value, for a size derived from a token without a number at the call. */
val Float.times1_5: Float get() = this * 1.5f

/** Double of the value, for a size derived from a token. */
val Float.times2: Float get() = this * 2f

/** Triple of the value, for a size derived from a token. */
val Float.times3: Float get() = this * 3f

/** Four times the value, for a size derived from a token. */
val Float.times4: Float get() = this * 4f

/** 50 % of the value, for centering and half steps. */
val Float.half: Float get() = this / 2f

/** 25 % of the value, for a part of a token. */
val Float.quarter: Float get() = this / 4f

/** 20 % of the value, for a part of a token. */
val Float.fifth: Float get() = this / 5f

/**
 * Moves a value from the range `fromMin`…`fromMax` to `toMin`…`toMax`, clamped to the ends, such as a scroll offset
 * to an opacity. An empty source range gives `toMin`.
 */
fun Float.mapRange(
    fromMin: Float,
    fromMax: Float,
    toMin: Float,
    toMax: Float
): Float = if (fromMin == fromMax) {
    toMin
} else {
    val clamped = this.coerceIn(fromMin.coerceAtMost(fromMax), fromMin.coerceAtLeast(fromMax))
    (clamped - fromMin) / (fromMax - fromMin) * (toMax - toMin) + toMin
}