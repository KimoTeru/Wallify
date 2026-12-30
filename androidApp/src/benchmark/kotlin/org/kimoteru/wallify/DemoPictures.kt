package org.kimoteru.wallify

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.Size
import java.io.File
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.user.ProfileImage

/** Width of a demo photo, as large as the backend sends one. */
private const val WIDTH = 1080

/** Side of a demo avatar. */
private const val AVATAR_SIDE = 256

/** Degrees of the circle of hues the pictures take their colors from. */
private const val HUE_CIRCLE = 360f

/** Stripes drawn over a photo, so that it has details to decode. */
private const val STRIPES = 40

/** JPEG quality of the drawn files. */
private const val QUALITY = 85

/** Height of a picture to its width, the way photos of a feed alternate. */
private val Proportions = listOf(1.5f, 0.66f, 1f, 1.25f)

/**
 * Pictures of the demo data in [directory], as large as the backend sends them: a phone decodes them during a scroll
 * like the real ones. They are drawn once, at the first start of the build.
 */
internal class DemoPictures(private val directory: File) {

    /** Width of every demo photo. */
    val width: Int = WIDTH

    /** Height of the photo at [index], the proportions taken in turn. */
    fun heightOf(index: Int): Int = (WIDTH * Proportions[index % Proportions.size]).toInt()

    /** The color a photo at [index] shows before its picture is decoded. */
    fun colorOf(index: Int): String = "#%06X".format(0xFFFFFF and hsv(hueOf(index), saturation = 0.7f, value = 0.6f))

    /** The addresses of the picture at [index]; every size is the same file. */
    fun photo(index: Int): PhotoUrls {
        val size = Size(WIDTH, heightOf(index % PHOTOS))
        val address = addressOf("photo-$index", size, hueOf(index)) { canvas, paint ->
            drawWaves(canvas, paint, hueOf(index))
        }

        return PhotoUrls(address, address, address, address, address, address)
    }

    /** [index] tells one face from another. */
    fun avatar(index: Int): ProfileImage {
        val size = Size(AVATAR_SIDE, AVATAR_SIDE)
        val address = addressOf("avatar-$index", size, hueOf(index * 5 + 2)) { canvas, paint ->
            val middle = AVATAR_SIDE / 2f
            paint.color = hsv(hueOf(index * 5 + 7), saturation = 0.25f, value = 1f)
            canvas.drawCircle(middle, AVATAR_SIDE * 0.4f, AVATAR_SIDE * 0.19f, paint)
            canvas.drawCircle(middle, AVATAR_SIDE * 1.02f, AVATAR_SIDE * 0.38f, paint)
        }

        return ProfileImage(small = address, medium = address, large = address)
    }

    /** The address of the picture file [name], drawn by [draw] over a gradient unless an earlier start has done it. */
    private fun addressOf(name: String, size: Size, hue: Float, draw: (Canvas, Paint) -> Unit): String {
        val file = File(directory, "demo-$name.jpg")
        if (!file.exists()) {
            val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.width.toFloat(), size.height.toFloat(),
                    hsv(hue, saturation = 0.7f, value = 0.9f),
                    hsv(hue + 60f, saturation = 0.8f, value = 0.3f),
                    Shader.TileMode.CLAMP
                )
            }
            val canvas = Canvas(bitmap).apply { drawPaint(paint) }
            paint.shader = null
            draw(canvas, paint)

            file.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, output) }
            bitmap.recycle()
        }

        return "file://${file.absolutePath}"
    }

    /** Slanted stripes in shades of [hue]. */
    private fun drawWaves(canvas: Canvas, paint: Paint, hue: Float) {
        paint.strokeWidth = 3f
        repeat(STRIPES) { stripe ->
            paint.color = Color.HSVToColor(120, floatArrayOf((hue + stripe * 9f) % HUE_CIRCLE, 0.5f, 1f))
            val share = stripe / STRIPES.toFloat()
            canvas.drawLine(0f, share * canvas.height, share * canvas.width, canvas.height.toFloat(), paint)
        }
    }

    /** The hue of the picture at [index]; the pictures share the circle evenly. */
    private fun hueOf(index: Int): Float = index % PHOTOS * HUE_CIRCLE / PHOTOS

    /** A color by its hue, saturation and brightness. */
    private fun hsv(hue: Float, saturation: Float, value: Float): Int =
        Color.HSVToColor(floatArrayOf(hue % HUE_CIRCLE, saturation, value))

    companion object {
        /** So many different pictures: the photos of the feed take them in turn. */
        const val PHOTOS = 12
    }
}