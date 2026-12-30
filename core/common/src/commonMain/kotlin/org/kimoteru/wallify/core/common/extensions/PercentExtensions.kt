package org.kimoteru.wallify.core.common.extensions

/** Keeps a share of a whole within 0..1; not a number counts as nothing done. */
fun Float.clampToPercent(): Float = when {
    isNaN() -> 0f
    this < 0f -> 0f
    this > 1f -> 1f
    else -> this
}

/** The same as for `Float`, for shares counted with double precision. */
fun Double.clampToPercent(): Double = when {
    isNaN() -> 0.0
    this < 0.0 -> 0.0
    this > 1.0 -> 1.0
    else -> this
}

/**
 * Converts a normalized fraction (0..1) to a pixel offset within [total].
 * Offsets can be 0, so no minimum is forced.
 */
fun Float.toPixelOffset(total: Int): Int = (clampToPercent() * total).toInt()

/**
 * Converts a normalized fraction (0..1) to a pixel size within [total].
 * Sizes must be positive, so the result is at least 1 pixel.
 */
fun Float.toPixelSize(total: Int): Int = if (isNaN()) 1 else toPixelOffset(total).coerceAtLeast(1)