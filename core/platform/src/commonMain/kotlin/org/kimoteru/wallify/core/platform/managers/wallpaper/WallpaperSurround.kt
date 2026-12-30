package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random
import org.kimoteru.wallify.core.model.wallpaper.PhotoBand
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.core.model.wallpaper.columns
import org.kimoteru.wallify.core.model.wallpaper.rows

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

/** How many times smaller the whole photo may be read to surround itself on a screen of [width] × [height]. */
internal fun WallpaperCrop.sampleOfWhole(photo: PixelArea, width: Int, height: Int): Int = photo.sampleFor(
    screenWidth = (width / (right - left)).roundToInt(),
    screenHeight = (height / (bottom - top)).roundToInt()
)

/**
 * How many times smaller the framed [area] of the photo may be read for a screen of [width] × [height]: as much as its
 * place there needs, which is less than the screen when the photo does not cover it.
 */
internal fun WallpaperCrop.sampleOfPart(area: PixelArea, width: Int, height: Int): Int {
    val place = photoPlace(width, height)

    return area.sampleFor(place.width, place.height)
}

/** The blurred [layer] of a screen of [width] × [height] with this whole photo, [photoWidth] wide, framed as [crop]. */
internal fun IntArray.layer(
    layer: WallpaperLayer,
    photoWidth: Int,
    crop: WallpaperCrop,
    width: Int,
    height: Int
): IntArray {
    val columns = crop.columns(layer).pixels(screenSize = width, photoSize = photoWidth)
    val rows = crop.rows(layer).pixels(screenSize = height, photoSize = size / photoWidth)
    val pixels = IntArray(width * height) { index -> this[rows[index / width] * photoWidth + columns[index % width]] }
    pixels.blurSurround(width = width, share = layer.blurShare)

    return pixels
}

/** Side of the square of [grain] that is repeated over the wallpaper. */
internal const val GRAIN_SIDE = 128

/** The strongest speck, of 255. */
private const val GRAIN_ALPHA = 3

/**
 * Black and white specks that lie over the even fill under the photo. A screen has too few steps between close colors,
 * and on a large even place their borders are seen as lines; the specks break them up.
 */
internal fun grain(): IntArray {
    val random = Random(seed = 1)

    return IntArray(GRAIN_SIDE * GRAIN_SIDE) {
        val speck = if (random.nextBoolean()) 0xFFFFFF else 0
        (random.nextInt(GRAIN_ALPHA + 1) shl 24) or speck
    }
}

/** Which pixel of the photo each pixel of the screen shows along one side. */
private fun List<PhotoBand>.pixels(screenSize: Int, photoSize: Int): IntArray = IntArray(screenSize) { index ->
    val place = (index + 0.5f) / screenSize
    val band = first { band -> place <= band.to || band === last() }
    val share = band.photoFrom + (band.photoTo - band.photoFrom) * (place - band.from) / (band.to - band.from)

    (share * photoSize).toInt().coerceIn(0, photoSize - 1)
}

/** Blurs an opaque picture [width] wide in place, the way the user has seen it. The radius is [share] of the width. */
internal fun IntArray.blurSurround(width: Int, share: Float) {
    val height = size / width
    val radius = ceil(width * share * BOX_SHARE).toInt()

    repeat(BOX_PASSES) {
        repeat(height) { row -> blurLine(start = row * width, step = 1, length = width, radius = radius) }
        repeat(width) { column -> blurLine(start = column, step = width, length = height, radius = radius) }
    }
}

/** Every pixel becomes the mean of its neighbours; past the ends the last pixel goes on. */
private fun IntArray.blurLine(start: Int, step: Int, length: Int, radius: Int) {
    val line = IntArray(length) { index -> this[start + index * step] }
    val window = radius * 2 + 1
    // Half a window rounds the mean to the nearest step: cut down, every pass would make the picture darker.
    var red = radius
    var green = radius
    var blue = radius

    /** Takes a pixel into the window of the mean with `sign` 1, out of it with -1. */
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