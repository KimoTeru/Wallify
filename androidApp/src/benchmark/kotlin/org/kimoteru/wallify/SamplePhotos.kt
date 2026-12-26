package org.kimoteru.wallify

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import java.io.File
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.photo

private const val PHOTOS = 120
private const val PICTURES = 12
private const val WIDTH = 1080
private const val HUE_CIRCLE = 360f
private const val STRIPES = 40
private const val QUALITY = 85

/** Height of a picture to its width, the way photos of a feed alternate. */
private val Proportions = listOf(1.5f, 0.66f, 1f, 1.25f)

/**
 * A feed of [PHOTOS] photos whose pictures lie in [directory], as large as the backend sends them: a phone decodes
 * them during a scroll like the real ones. They are drawn once, at the first start of the build.
 */
internal class SamplePhotos(private val directory: File) {

    val photos: List<Photo> = List(PHOTOS) { index ->
        val picture = index % PICTURES
        val address = "file://${pictureOf(picture).absolutePath}"

        photo(
            id = "sample-$index",
            width = WIDTH,
            height = heightOf(picture),
            color = "#26404D",
            tags = listOf("lake"),
            user = SampleData.currentUser
        ).copy(urls = PhotoUrls(address, address, address, address, address, address))
    }

    private fun heightOf(picture: Int): Int = (WIDTH * Proportions[picture % Proportions.size]).toInt()

    private fun pictureOf(picture: Int): File {
        val file = File(directory, "benchmark-$picture.jpg")
        if (file.exists()) return file

        val height = heightOf(picture)
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val hue = picture * HUE_CIRCLE / PICTURES
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), height.toFloat(),
                Color.HSVToColor(floatArrayOf(hue, 0.7f, 0.9f)),
                Color.HSVToColor(floatArrayOf((hue + 60f) % HUE_CIRCLE, 0.8f, 0.3f)),
                Shader.TileMode.CLAMP
            )
        }

        with(Canvas(bitmap)) {
            drawPaint(paint)
            paint.shader = null
            paint.strokeWidth = 3f
            repeat(STRIPES) { stripe ->
                paint.color = Color.HSVToColor(120, floatArrayOf((hue + stripe * 9f) % HUE_CIRCLE, 0.5f, 1f))
                val share = stripe / STRIPES.toFloat()
                drawLine(0f, share * height, share * WIDTH, height.toFloat(), paint)
            }
        }
        file.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, output) }
        bitmap.recycle()

        return file
    }
}