package org.kimoteru.wallify.core.common.extensions

fun Float.clampToPercent(): Float = when {
    isNaN() -> 0f
    this < 0f -> 0f
    this > 1f -> 1f
    else -> this
}

fun Double.clampToPercent(): Double = when {
    isNaN() -> 0.0
    this < 0.0 -> 0.0
    this > 1.0 -> 1.0
    else -> this
}

fun Float.toPixelOffset(total: Int): Int = (clampToPercent() * total).toInt()

/** A size must be positive, so it is at least 1 pixel. */
fun Float.toPixelSize(total: Int): Int = if (isNaN()) 1 else toPixelOffset(total).coerceAtLeast(1)