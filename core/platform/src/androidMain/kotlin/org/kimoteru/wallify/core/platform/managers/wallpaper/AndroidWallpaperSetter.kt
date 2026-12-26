package org.kimoteru.wallify.core.platform.managers.wallpaper

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import java.io.InputStream
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.koin.core.annotation.Singleton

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
                val wallpaperId = manager.setBitmap(readPart(location, crop), null, true, screens.flags())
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
    private fun readPart(location: String, crop: WallpaperCrop): Bitmap =
        checkNotNull(context.contentResolver.openInputStream(Uri.parse(location))).use { file ->
            val decoder = checkNotNull(regionDecoder(file)) { "The photo cannot be read" }
            try {
                val screen = screenSize()
                val part = decoder.read(crop.toPixels(decoder.width, decoder.height), screen.x, screen.y)
                if (crop.isPastEdge) decoder.surround(part, crop, screen) else part
            } finally {
                decoder.recycle()
            }
        }

    private fun BitmapRegionDecoder.read(area: PixelArea, width: Int, height: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inSampleSize = area.sampleFor(width, height) }

        return checkNotNull(decodeRegion(area.toRect(), options)) { "The photo cannot be read" }
    }

    /** The [part] of the photo on its place, and the same photo, blurred, on the rest of the [screen]. */
    private fun BitmapRegionDecoder.surround(part: Bitmap, crop: WallpaperCrop, screen: Point): Bitmap {
        val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
        val width = screen.x / SURROUND_SHRINK
        val height = screen.y / SURROUND_SHRINK
        val covering = read(coveringPart(this.width, this.height, width, height), width, height)

        val around = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(around).drawBitmap(covering, null, Rect(0, 0, width, height), smooth)
        val pixels = IntArray(width * height).also { around.getPixels(it, 0, width, 0, 0, width, height) }
        pixels.blurSurround(width)
        around.setPixels(pixels, 0, width, 0, 0, width, height)

        return Bitmap.createBitmap(screen.x, screen.y, Bitmap.Config.ARGB_8888).also { wallpaper ->
            Canvas(wallpaper).run {
                drawBitmap(around, null, Rect(0, 0, screen.x, screen.y), smooth)
                drawBitmap(part, null, crop.photoPlace(screen.x, screen.y).toRect(), smooth)
            }
        }
    }

    private fun PixelArea.toRect() = Rect(left, top, left + width, top + height)

    private fun regionDecoder(file: InputStream): BitmapRegionDecoder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BitmapRegionDecoder.newInstance(file)
        } else {
            @Suppress("DEPRECATION")
            BitmapRegionDecoder.newInstance(file, false)
        }

    /** The whole screen: the size the app is given may be without the system bars. */
    private fun screenSize(): Point = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            .run { Point(width(), height()) }
    } else {
        context.resources.displayMetrics.run { Point(widthPixels, heightPixels) }
    }

    private fun List<WallpaperScreen>.flags(): Int = fold(0) { flags, screen ->
        flags or when (screen) {
            WallpaperScreen.Home -> WallpaperManager.FLAG_SYSTEM
            WallpaperScreen.Lock -> WallpaperManager.FLAG_LOCK
        }
    }
}