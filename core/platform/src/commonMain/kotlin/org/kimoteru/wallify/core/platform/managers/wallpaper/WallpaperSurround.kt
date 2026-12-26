package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.math.ceil
import kotlin.math.roundToInt
import org.kimoteru.wallify.core.model.wallpaper.WALLPAPER_BLUR_SHARE
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop

/** The blurred photo is prepared this much smaller than the screen: nobody sees the difference, and it is fast. */
internal const val SURROUND_SHRINK = 8

/** How many blurs of a box look like one of Gauss. */
private const val BOX_PASSES = 3

/** The radius of a blur in Compose is this much larger than the spread of the curve, and so than the box. */
private const val BOX_SHARE = 0.577f

/** The photo leaves a part of the screen empty. */
internal val WallpaperCrop.isPastEdge: Boolean
    get() = left < 0f || top < 0f || right > 1f || bottom > 1f

/** Where the photo itself lies on a screen of [width] × [height]. */
internal fun WallpaperCrop.photoPlace(width: Int, height: Int): PixelArea {
    val x = ((left.coerceAtLeast(0f) - left) / (right - left) * width).roundToInt()
    val y = ((top.coerceAtLeast(0f) - top) / (bottom - top) * height).roundToInt()
    val end = ((right.coerceAtMost(1f) - left) / (right - left) * width).roundToInt()
    val lower = ((bottom.coerceAtMost(1f) - top) / (bottom - top) * height).roundToInt()

    return PixelArea(left = x, top = y, width = (end - x).coerceAtLeast(1), height = (lower - y).coerceAtLeast(1))
}

/** The middle part of a photo of [photoWidth] × [photoHeight] that covers a screen of [width] × [height]. */
internal fun coveringPart(photoWidth: Int, photoHeight: Int, width: Int, height: Int): PixelArea {
    val scale = maxOf(width / photoWidth.toFloat(), height / photoHeight.toFloat())
    val partWidth = (width / scale).roundToInt().coerceIn(1, photoWidth)
    val partHeight = (height / scale).roundToInt().coerceIn(1, photoHeight)

    return PixelArea(
        left = (photoWidth - partWidth) / 2,
        top = (photoHeight - partHeight) / 2,
        width = partWidth,
        height = partHeight
    )
}

/** Blurs an opaque picture [width] wide in place, the way the user has seen it around the photo. */
internal fun IntArray.blurSurround(width: Int) {
    val height = size / width
    val radius = ceil(width * WALLPAPER_BLUR_SHARE * BOX_SHARE).toInt()

    repeat(BOX_PASSES) {
        repeat(height) { row -> blurLine(start = row * width, step = 1, length = width, radius = radius) }
        repeat(width) { column -> blurLine(start = column, step = width, length = height, radius = radius) }
    }
}

/** Every pixel becomes the mean of its neighbours; past the ends the last pixel goes on. */
private fun IntArray.blurLine(start: Int, step: Int, length: Int, radius: Int) {
    val line = IntArray(length) { index -> this[start + index * step] }
    val window = radius * 2 + 1
    var red = 0
    var green = 0
    var blue = 0

    fun add(index: Int, sign: Int) {
        val pixel = line[index.coerceIn(0, length - 1)]
        red += sign * (pixel shr 16 and 0xFF)
        green += sign * (pixel shr 8 and 0xFF)
        blue += sign * (pixel and 0xFF)
    }

    for (index in -radius..radius) add(index, sign = 1)
    for (index in 0 until length) {
        this[start + index * step] =
            (0xFF shl 24) or (red / window shl 16) or (green / window shl 8) or (blue / window)
        add(index + radius + 1, sign = 1)
        add(index - radius, sign = -1)
    }
}