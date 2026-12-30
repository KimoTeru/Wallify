package org.kimoteru.wallify.core.platform.managers.wallpaper

import android.app.Application
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import java.io.File
import kotlin.io.path.createTempFile
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The left half of the photo is red, the right one is blue: the picture the system gets shows what was framed. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidWallpaperSetterTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = shadowOf(WallpaperManager.getInstance(context))
    private val setter = AndroidWallpaperSetter(context, AppDispatchersImpl())
    private val photo: File = createTempFile("photo", ".png").toFile().also(::drawPhoto)

    @AfterTest
    fun deletePhoto() {
        photo.delete()
    }

    @Test
    fun framedPartGoesToBothScreensAsOnePicture() {
        set(LeftHalf, WallpaperScreen.Home, WallpaperScreen.Lock)

        listOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK).forEach { screen ->
            assertEquals(Color.RED, middleOf(manager.getBitmap(screen)))
        }
    }

    @Test
    fun eachScreenGetsItsOwnPart() {
        set(mapOf(WallpaperScreen.Home to LeftHalf, WallpaperScreen.Lock to RightHalf))

        assertEquals(Color.RED, middleOf(manager.getBitmap(WallpaperManager.FLAG_SYSTEM)))
        assertEquals(Color.BLUE, middleOf(manager.getBitmap(WallpaperManager.FLAG_LOCK)))
    }

    /** Above and under a photo that is not high enough there is its own blurred copy, not an empty place. */
    @Test
    fun photoPastItsEdgeIsSurroundedWithItself() {
        set(WallpaperCrop(left = 0f, top = -1f, right = 0.5f, bottom = 2f), WallpaperScreen.Home)

        val wallpaper = checkNotNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
        assertEquals(setter.screenRatio, wallpaper.width / wallpaper.height.toFloat(), absoluteTolerance = 0.01f)
        assertEquals(Color.RED, middleOf(wallpaper))
        assertTrue(Color.alpha(wallpaper.getPixel(2, 2)) == 255)
    }

    /** Over the red half the wallpaper goes on red, over the blue one blue, and no line is seen at the edge. */
    @Test
    fun photoGoesOnPastItsEdgeWithoutASeam() {
        set(WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f), WallpaperScreen.Home)

        val wallpaper = checkNotNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
        val edge = wallpaper.height / 3
        val reds = (edge - 20..edge + 20).map { y -> Color.red(wallpaper.getPixel(wallpaper.width / 10, y)) }
        assertTrue(reds.min() > 200, "The colors of the edge do not go on: $reds")
        assertTrue(reds.zipWithNext { upper, lower -> abs(lower - upper) }.max() < 12, "The edge is seen: $reds")
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-mdpi")
    fun frameOfAnUprightScreenIsNotStretchedOnATurnedPhone() = runBlocking<Unit> {
        val crop = WallpaperCrop(left = 0f, top = -1f, right = 0.5f, bottom = 2f)
        val placement = WallpaperPlacement(mapOf(WallpaperScreen.Home to crop), screenRatio = 0.45f)

        assertIs<Response.Success<Unit>>(setter.set(Uri.fromFile(photo).toString(), "photo", placement))

        val wallpaper = checkNotNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
        assertEquals(360 to 800, wallpaper.width to wallpaper.height)
    }

    @Test
    fun unreadablePhotoIsAnError() = runBlocking<Unit> {
        photo.writeText("not a picture")

        val placement = WallpaperPlacement(mapOf(WallpaperScreen.Home to LeftHalf), setter.screenRatio)
        assertIs<Response.Error>(setter.set(Uri.fromFile(photo).toString(), "photo", placement))
    }

    @Test
    fun lockScreenIsSetByTheAppItself() = runBlocking {
        assertEquals(LockScreenWallpaper.Own, setter.lockScreen)

        assertIs<Response.Success<Unit>>(setter.openLockScreenSettings())
        assertEquals(Intent.ACTION_SET_WALLPAPER, shadowOf(context).nextStartedActivity.action)
    }

    private fun set(crop: WallpaperCrop, vararg screens: WallpaperScreen) = set(screens.associateWith { crop })

    private fun set(crops: Map<WallpaperScreen, WallpaperCrop>) = runBlocking<Unit> {
        val placement = WallpaperPlacement(crops, setter.screenRatio)
        val answer = setter.set(Uri.fromFile(photo).toString(), "photo", placement)

        assertIs<Response.Success<Unit>>(answer, "$answer")
    }

    private fun middleOf(picture: Bitmap?): Int = checkNotNull(picture).run { getPixel(width / 2, height / 2) }

    private fun drawPhoto(file: File) {
        val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        val paint = Paint()
        Canvas(bitmap).run {
            drawRect(0f, 0f, 100f, 100f, paint.apply { color = Color.RED })
            drawRect(100f, 0f, 200f, 100f, paint.apply { color = Color.BLUE })
        }
        file.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
    }

    private companion object {
        val LeftHalf = WallpaperCrop(left = 0f, top = 0f, right = 0.45f, bottom = 1f)
        val RightHalf = WallpaperCrop(left = 0.55f, top = 0f, right = 1f, bottom = 1f)
    }
}