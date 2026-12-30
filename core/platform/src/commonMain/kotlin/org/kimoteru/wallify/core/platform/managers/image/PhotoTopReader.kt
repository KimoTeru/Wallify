package org.kimoteru.wallify.core.platform.managers.image

import kotlin.math.abs
import kotlin.math.sqrt

/** The upper part of the photo that is looked at. */
internal const val TOP_SHARE = 0.07f

/** The photo is read this small: it is enough to tell the sky from leaves, and mostly it is in the cache already. */
internal const val TOP_READ_SIZE = 256

/** The strip is looked at as so many patches: one leaf or a bird must not decide. */
private const val PATCHES_ACROSS = 64

/** Rows of patches: the strip is low, so few are enough. */
private const val PATCHES_DOWN = 3

/**
 * The mean difference between neighbouring patches, of 255. Taken from 60 tops of real photos: the sky, clouds, fog and
 * calm water gave up to 3, and hills, leaves, rocks and waves gave 5 and more.
 */
private const val MAX_ROUGHNESS = 3.5f

/** The spread of the colors: without it a dark hill beside a bright sky is even, for it has only one border. */
private const val MAX_SPREAD = 35f

/** The upper strip of a photo: rows of [width] colors without transparency. */
class PhotoTop(val width: Int, val pixels: IntArray)

/** Reads the photo of an address through the cache of the images. */
interface PhotoTopReader {

    /** `null` when the photo cannot be loaded. */
    suspend fun read(url: String): PhotoTop?
}

/**
 * The colors of this edge can go on past it as an even fill, and it looks like more of the same photo. Out of leaves or
 * rocks a fill of one color would be seen as a patch.
 */
fun PhotoTop.isCalm(): Boolean {
    val height = pixels.size / width
    val across = minOf(PATCHES_ACROSS, width)
    val down = minOf(PATCHES_DOWN, height)
    val hasNeighbours = across >= 2 && down >= 1

    return hasNeighbours && isEven(across, down)
}

/** Whether neighbouring patches of the strip differ little and no color strays far from the mean one. */
private fun PhotoTop.isEven(across: Int, down: Int): Boolean {
    val patches = List(down) { y -> List(across) { x -> patch(x, across, y, down) } }
    val roughness = patches.flatMap { row -> row.zipWithNext { left, right -> left.differenceTo(right) } }.average()

    return roughness <= MAX_ROUGHNESS && patches.flatten().spread() <= MAX_SPREAD
}

/** The mean color of a patch: its red, green and blue. */
private fun PhotoTop.patch(x: Int, across: Int, y: Int, down: Int): FloatArray {
    val height = pixels.size / width
    val columns = x * width / across until (x + 1) * width / across
    val rows = y * height / down until (y + 1) * height / down
    val sum = FloatArray(3)

    for (row in rows) {
        for (column in columns) {
            val pixel = pixels[row * width + column]
            sum[0] += (pixel shr 16 and 0xFF).toFloat()
            sum[1] += (pixel shr 8 and 0xFF).toFloat()
            sum[2] += (pixel and 0xFF).toFloat()
        }
    }

    val count = rows.count() * columns.count()
    return FloatArray(3) { channel -> sum[channel] / count }
}

/** How far two colors are apart: by the channel that differs most. */
private fun FloatArray.differenceTo(other: FloatArray): Float = indices.maxOf { channel ->
    abs(this[channel] - other[channel])
}

/** The standard deviation of the channel that changes most. */
private fun List<FloatArray>.spread(): Float = (0..2).maxOf { channel ->
    val mean = map { color -> color[channel] }.average().toFloat()
    sqrt(map { color -> (color[channel] - mean) * (color[channel] - mean) }.average()).toFloat()
}