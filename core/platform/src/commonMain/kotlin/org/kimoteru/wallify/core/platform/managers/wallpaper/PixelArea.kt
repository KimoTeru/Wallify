package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.math.roundToInt
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop

/** A part of a picture in its own pixels. */
internal data class PixelArea(val left: Int, val top: Int, val width: Int, val height: Int)

/** Never empty and never past the edges of a picture of [width] × [height]. */
internal fun WallpaperCrop.toPixels(width: Int, height: Int): PixelArea {
    val x = (left * width).roundToInt().coerceIn(0, width - 1)
    val y = (top * height).roundToInt().coerceIn(0, height - 1)

    return PixelArea(
        left = x,
        top = y,
        width = ((right * width).roundToInt() - x).coerceIn(1, width - x),
        height = ((bottom * height).roundToInt() - y).coerceIn(1, height - y)
    )
}

/** How many times smaller this part may be read and still fill a screen: a power of two, the way the decoders skip. */
internal fun PixelArea.sampleFor(screenWidth: Int, screenHeight: Int): Int {
    var sample = 1
    while (width / (sample * 2) >= screenWidth && height / (sample * 2) >= screenHeight) sample *= 2

    return sample
}