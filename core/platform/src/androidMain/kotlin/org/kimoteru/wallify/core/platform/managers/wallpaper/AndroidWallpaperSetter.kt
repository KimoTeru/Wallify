package org.kimoteru.wallify.core.platform.managers.wallpaper

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Point
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import java.io.InputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WALLPAPER_FADE_CURVE
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperFade
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.fades
import org.koin.core.annotation.Singleton

/** Sets the home and lock screen wallpaper through `WallpaperManager`, reading only the framed part of the photo. */
@Singleton
class AndroidWallpaperSetter(
    private val context: Context,
    private val dispatchers: AppDispatchers
) : WallpaperSetter {

    override val lockScreen: LockScreenWallpaper = LockScreenWallpaper.Own

    override val screenRatio: Float
        get() = screenSize().run { x.toFloat() / y }

    // The permission is in the manifest of the app; it is given at the installation.
    @SuppressLint("MissingPermission")
    override suspend fun set(
        location: String,
        name: String,
        placement: WallpaperPlacement
    ): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            val manager = WallpaperManager.getInstance(context)
            check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "The wallpaper cannot be changed" }

            // The same part for both screens is one picture for the system.
            placement.crops.keys.groupBy(placement.crops::getValue).forEach { (crop, screens) ->
                val part = readPart(location, crop, placement.screenRatio)
                val wallpaperId = manager.setBitmap(part, null, true, screens.flags())
                // Zero is the answer of a system that did not take the picture.
                check(wallpaperId != 0) { "The system refused the wallpaper" }
            }
        }
    }

    /** The app sets the lock screen itself; the chooser of the system is only for a caller that asks for it. */
    override suspend fun openLockScreenSettings(): Response<Unit> = responseOf {
        context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** The original may have fifty megapixels: only the framed part is read, and not larger than the screen needs. */
    private fun readPart(location: String, crop: WallpaperCrop, screenRatio: Float): Bitmap =
        checkNotNull(context.contentResolver.openInputStream(location.toUri())).use { file ->
            val decoder = checkNotNull(regionDecoder(file)) { "The photo cannot be read" }
            try {
                val screen = framedScreenSize(screenRatio)
                val area = crop.toPixels(decoder.width, decoder.height)
                val part = decoder.read(area, sample = crop.sampleOfPart(area, screen.x, screen.y))
                if (crop.isPastEdge) decoder.fillAroundPart(part, crop, screen) else part
            } finally {
                decoder.recycle()
            }
        }

    /** Decodes only [area] of the photo, [sample] times smaller. */
    private fun BitmapRegionDecoder.read(area: PixelArea, sample: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inSampleSize = sample }

        return checkNotNull(decodeRegion(area.toRect(), options)) { "The photo cannot be read" }
    }

    /** The [part] of the photo on its place, fading into the colors of its edge ([WallpaperLayer]). */
    private fun BitmapRegionDecoder.fillAroundPart(part: Bitmap, crop: WallpaperCrop, screen: Point): Bitmap {
        val width = screen.x / SURROUND_SHRINK
        val height = screen.y / SURROUND_SHRINK
        val photo = PixelArea(left = 0, top = 0, width = this.width, height = this.height)
        val whole = read(photo, sample = crop.sampleOfWhole(photo, width, height))

        val pixels = whole.pixels()

        return createBitmap(screen.x, screen.y).also { wallpaper ->
            val canvas = Canvas(wallpaper)
            listOf(WallpaperLayer.Fill, WallpaperLayer.Extension).forEach { layer ->
                val colors = pixels.layer(layer, whole.width, crop, width, height)
                val blurred = Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888)
                val fades = crop.fades(layer, screen.ratio)
                canvas.drawFaded(blurred, Rect(0, 0, screen.x, screen.y), fades, screen)
            }
            val specks = Bitmap.createBitmap(grain(), GRAIN_SIDE, GRAIN_SIDE, Bitmap.Config.ARGB_8888)
            canvas.drawPaint(
                Paint().apply { shader = BitmapShader(specks, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
            )
            val place = crop.photoPlace(screen.x, screen.y).toRect()
            canvas.drawFaded(part, place, crop.fades(WallpaperLayer.Photo, screen.ratio), screen)
        }
    }

    /** In a layer of its own: the [fades] take away only this picture and not what is under it. */
    private fun Canvas.drawFaded(picture: Bitmap, place: Rect, fades: List<WallpaperFade>, screen: Point) {
        saveLayer(null, null)
        drawBitmap(picture, null, place, Paint(Paint.FILTER_BITMAP_FLAG))
        fades.forEach { fade -> drawPaint(fade.mask(screen)) }
        restore()
    }

    /** The colors of the bitmap row after row, as the surround is counted on. */
    private fun Bitmap.pixels(): IntArray =
        IntArray(width * height).also { pixels -> getPixels(pixels, 0, width, 0, 0, width, height) }

    /** The paint that keeps a layer where this fade leaves it and takes it away where the fade ends. */
    private fun WallpaperFade.mask(screen: Point): Paint {
        val across = if (isVertical) 0f else screen.x.toFloat()
        val along = if (isVertical) screen.y.toFloat() else 0f
        val colors = WALLPAPER_FADE_CURVE.map { alpha -> Color.argb((alpha * 255).roundToInt(), 0, 0, 0) }.toIntArray()

        return Paint().apply {
            shader = LinearGradient(
                from * across, from * along, to * across, to * along, colors, null, Shader.TileMode.CLAMP
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
    }

    /** The same area as a rectangle of Android. */
    private fun PixelArea.toRect() = Rect(left, top, left + width, top + height)

    /** A decoder of parts of the picture, `null` when the format cannot be read by parts. */
    private fun regionDecoder(file: InputStream): BitmapRegionDecoder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BitmapRegionDecoder.newInstance(file)
        } else {
            @Suppress("DEPRECATION")
            BitmapRegionDecoder.newInstance(file, false)
        }

    /** Width / height of a picture as large as this. */
    private val Point.ratio: Float
        get() = x.toFloat() / y

    /**
     * The screen as it was framed, [ratio] wide to high: by now the phone may be turned, so only its longer side is
     * taken from the device.
     */
    private fun framedScreenSize(ratio: Float): Point {
        val side = screenSize().run { maxOf(x, y) }

        return if (ratio < 1f) Point((side * ratio).roundToInt(), side) else Point(side, (side / ratio).roundToInt())
    }

    /** The whole screen: the size the app is given may be without the system bars. */
    private fun screenSize(): Point = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            .run { Point(width(), height()) }
    } else {
        context.resources.displayMetrics.run { Point(widthPixels, heightPixels) }
    }

    /** The flags `WallpaperManager` takes for these screens. */
    private fun List<WallpaperScreen>.flags(): Int = fold(0) { flags, screen ->
        flags or when (screen) {
            WallpaperScreen.Home -> WallpaperManager.FLAG_SYSTEM
            WallpaperScreen.Lock -> WallpaperManager.FLAG_LOCK
        }
    }
}