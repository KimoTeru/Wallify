package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntSize
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.IRect
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.presentation.photo.LocalPhotoFlight
import org.kimoteru.wallify.core.presentation.photo.LocalPhotoFlightProgress
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi

/** The photo is red at its left edge, blue at the right one and green between them; a phone window cuts the edges. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class PhotoFlightScreenTest {

    private val cardPlace = Rect(Offset(20f, 300f), Size(200f, 300f))
    private val window = IntSize(TestWindow.Phone.width.toInt(), TestWindow.Phone.height.toInt())
    @BeforeTest
    fun showStripes() = SingletonImageLoader.setUnsafe(
        ImageLoader.Builder(PlatformContext.INSTANCE)
            .components {
                add(
                    Interceptor { chain ->
                        SuccessResult(stripes().asImage(), chain.request, DataSource.MEMORY_CACHE)
                    }
                )
            }
            .build()
    )

    @AfterTest
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun flightStartsWithThePictureOfTheCard() = flightTest(progress = 0.08f) { pixels ->
        val y = cardPlace.center.y.toInt()
        val colors = (0 until pixels.width).map { x -> pixels[x, y] }

        assertTrue(colors.any { it == Color.Red } && colors.any { it == Color.Blue }, "The photo is cut: its edges")
    }

    @Test
    fun landedPhotoFillsTheWindow() = flightTest(progress = 1f) { pixels ->
        val y = pixels.height / 2

        assertEquals(listOf(Color.Green, Color.Green), listOf(pixels[1, y], pixels[pixels.width - 2, y]))
    }

    private fun flightTest(progress: Float, check: (PixelMap) -> Unit) {
        val flight = PhotoFlight().also { it.begin(photoId = "p1", start = cardPlace, window = window) }

        screenTest(
            screen = {
                CompositionLocalProvider(
                    LocalPhotoFlight provides flight,
                    LocalPhotoFlightProgress provides mutableFloatStateOf(progress)
                ) {
                    PhotoUi(component = LoadingPhoto)
                }
            }
        ) {
            mainClock.autoAdvance = false
            mainClock.advanceTimeBy(1_000)

            check(onRoot().captureToImage().toPixelMap())
        }
    }

    private fun stripes(): Bitmap = Bitmap().apply {
        allocN32Pixels(200, 300)
        erase(Color.Green.toArgb())
        erase(Color.Red.toArgb(), IRect.makeXYWH(0, 0, 20, 300))
        erase(Color.Blue.toArgb(), IRect.makeXYWH(180, 0, 20, 300))
    }

    private object LoadingPhoto : PhotoComponent {
        override val collections = loaded<PhotoCollection>()

        @Composable
        override fun getUiState(): UiState = UiState(
            image = PhotoImageUi(
                photoId = "p1",
                lowUrl = "photo",
                highUrl = "photo",
                fullUrl = "photo",
                placeholderKey = "photo",
                colorArgb = null,
                aspectRatio = 200f / 300f
            )
        )
    }
}