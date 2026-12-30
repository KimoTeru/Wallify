package org.kimoteru.wallify.core.designsystem.ui.image

import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Dimension
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode

/** The default limit of Coil, which all modern devices support. */
private const val MAX_BITMAP_SIDE_PX = 4_096

/** How much to multiply the sides of a source to [scale] it to [size]; a side that is not set asks for nothing. */
internal fun decodeScale(srcWidth: Int, srcHeight: Int, size: Size, scale: Scale): Double {
    val asked = listOfNotNull(size.width.scaleOf(srcWidth), size.height.scaleOf(srcHeight))
    val wanted = if (scale == Scale.FILL) asked.maxOrNull() else asked.minOrNull()
    val limit = MAX_BITMAP_SIDE_PX / maxOf(srcWidth, srcHeight).toDouble()

    return (wanted ?: 1.0).coerceAtMost(limit)
}

private fun Dimension.scaleOf(sourceSide: Int): Double? =
    (this as? Dimension.Pixels)?.let { pixels -> pixels.px / sourceSide.toDouble() }

/**
 * The own decoder of Coil for Desktop makes an image smaller by the nearest pixel: most of the pixels are thrown away,
 * and a photo gets grain and stairs on its lines. Android has a smooth decoder of the system.
 *
 * A filter of Skia looks at 2–4 pixels around a point, so more than twice smaller it skips pixels too; that is why a
 * small image is made by halves.
 */
internal class SmoothImageDecoder(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult {
        val bytes = source.source().use { it.readByteArray() }

        return Image.makeFromEncoded(bytes).use { image ->
            val scale = image.scale()
            val bitmap = image.toBitmap(
                outWidth = (image.width * scale).toInt().coerceAtLeast(1),
                outHeight = (image.height * scale).toInt().coerceAtLeast(1)
            ).setImmutable()

            DecodeResult(image = bitmap.asImage(), isSampled = bitmap.width < image.width)
        }
    }

    private fun Image.scale(): Double {
        val scale = decodeScale(srcWidth = width, srcHeight = height, size = options.size, scale = options.scale)

        return if (options.precision == Precision.INEXACT) scale.coerceAtMost(1.0) else scale
    }

    private fun Image.toBitmap(outWidth: Int, outHeight: Int): Bitmap {
        val canHalve = width >= outWidth * 2 && height >= outHeight * 2

        return if (canHalve) halved(outWidth, outHeight) else drawn(outWidth, outHeight, SamplingMode.MITCHELL)
    }

    private fun Image.halved(outWidth: Int, outHeight: Int): Bitmap =
        drawn(width / 2, height / 2, SamplingMode.LINEAR).use { half ->
            Image.makeFromBitmap(half.setImmutable()).use { image ->
                image.toBitmap(outWidth, outHeight)
            }
        }

    private fun Image.drawn(outWidth: Int, outHeight: Int, sampling: SamplingMode): Bitmap {
        val bitmap = Bitmap()
        // Without the memory the bitmap stays empty, and the photo would be a blank one instead of a failed one.
        if (!bitmap.allocN32Pixels(outWidth, outHeight)) {
            bitmap.close()
            error("No memory for an image of $outWidth × $outHeight")
        }

        Canvas(bitmap).use { canvas ->
            canvas.drawImageRect(
                image = this,
                src = Rect.makeWH(width.toFloat(), height.toFloat()),
                dst = Rect.makeWH(outWidth.toFloat(), outHeight.toFloat()),
                samplingMode = sampling,
                paint = null,
                strict = true
            )
        }

        return bitmap
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder =
            SmoothImageDecoder(source = result.source, options = options)
    }
}