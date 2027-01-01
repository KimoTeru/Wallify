package org.kimoteru.wallify.core.designsystem.ui.image

import coil3.PlatformContext
import coil3.decode.ImageSource
import coil3.request.Options
import coil3.size.Dimension
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import coil3.toBitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Color
import org.jetbrains.skia.IRect
import org.jetbrains.skia.Image

class SmoothImageDecoderTest {

    /** Stripes of one pixel become gray. The nearest pixel would leave them black and white. */
    @Test
    fun smallerImageMixesItsPixels() = runTest {
        listOf(200, 100, 60).forEach { size ->
            val result = decode(Size(size, size))

            assertEquals(size, result.width)
            for (x in 5 until size - 5) {
                val gray = Color.getR(result.getColor(x, size / 2))
                assertTrue(abs(gray - MIDDLE_GRAY) < TOLERANCE, "$size: $gray at $x")
            }
        }
    }

    @Test
    fun imageIsNotEnlarged() = runTest {
        assertEquals(SOURCE_SIZE, decode(Size(SOURCE_SIZE * 2, SOURCE_SIZE * 2)).width)
        assertEquals(SOURCE_SIZE, decode(Size.ORIGINAL).width)
    }

    /** Half of an odd side is rounded, and the rounding must not get into the size of the result. */
    @Test
    fun veryNarrowImageKeepsItsProportions() = runTest {
        val result = decode(size = Size(2, 40), image = stripes(width = 5, height = 100))

        assertEquals(2 to 40, result.width to result.height)
    }

    @Test
    fun fillCoversTheSizeAndFitStaysInsideIt() {
        assertEquals(0.5, decodeScale(srcWidth = 400, srcHeight = 200, size = Size(100, 100), scale = Scale.FILL))
        assertEquals(0.25, decodeScale(srcWidth = 400, srcHeight = 200, size = Size(100, 100), scale = Scale.FIT))
    }

    @Test
    fun sideThatIsNotSetFollowsTheOtherOne() {
        val size = Size(Dimension.Undefined, Dimension(100))

        assertEquals(0.5, decodeScale(srcWidth = 400, srcHeight = 200, size = size, scale = Scale.FILL))
        assertEquals(0.5, decodeScale(srcWidth = 400, srcHeight = 200, size = size, scale = Scale.FIT))
    }

    @Test
    fun largestSideIsLimited() {
        assertEquals(0.5, decodeScale(srcWidth = 8_192, srcHeight = 100, size = Size.ORIGINAL, scale = Scale.FIT))
        assertEquals(0.5, decodeScale(srcWidth = 100, srcHeight = 8_192, size = Size(200, 16_384), scale = Scale.FILL))
    }

    private suspend fun decode(size: Size, image: ByteArray = stripes()): Bitmap {
        val options = Options(
            context = PlatformContext.INSTANCE,
            size = size,
            scale = Scale.FILL,
            precision = Precision.INEXACT
        )
        val source = ImageSource(source = Buffer().write(image), fileSystem = FileSystem.SYSTEM)

        return SmoothImageDecoder(source, options).decode().image.toBitmap()
    }

    private fun stripes(width: Int = SOURCE_SIZE, height: Int = SOURCE_SIZE): ByteArray {
        val bitmap = Bitmap()
        bitmap.allocN32Pixels(width, height)
        for (x in 0 until width) {
            val color = if (x % 2 == 0) Color.BLACK else Color.WHITE
            bitmap.erase(color, IRect.makeXYWH(x, 0, 1, height))
        }
        return checkNotNull(Image.makeFromBitmap(bitmap).encodeToData()).bytes
    }

    private companion object {
        const val SOURCE_SIZE = 400
        const val MIDDLE_GRAY = 128
        const val TOLERANCE = 12
    }
}