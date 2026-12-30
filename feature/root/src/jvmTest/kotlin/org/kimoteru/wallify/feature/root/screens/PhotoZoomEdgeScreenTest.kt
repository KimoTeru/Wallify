package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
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
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.IRect
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi

/** A 4:5 photo, red at its left edge, on a tall phone window: its sides are past the edges of the screen. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class PhotoZoomEdgeScreenTest {

    /** The card the photo was opened from: the screen draws it while the photo is read. */
    private val card = PhotoCardUi(
        id = "p1",
        imageUrl = "photo",
        lowImageUrl = "photo",
        aspectRatio = 4f / 5f,
        colorArgb = null,
        author = null
    )

    /** Gives the striped picture for every address. */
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
    fun enlargedUprightPhotoIsDraggedToItsRealEdge() = screenTest(
        screen = { PhotoUi(component = LoadingPhoto, openedCard = card) }
    ) {
        onRoot().performTouchInput { doubleClick(Offset(200f, 300f)) }
        waitForIdle()

        repeat(4) {
            onRoot().performTouchInput { swipeRight(startX = 20f, endX = 380f) }
            waitForIdle()
        }

        assertEquals(Color.Red, onRoot().captureToImage().toPixelMap()[1, 300])
    }

    /** The picture: red at the left edge, green in the rest. */
    private fun stripes(): Bitmap = Bitmap().apply {
        allocN32Pixels(400, 500)
        erase(Color.Green.toArgb())
        erase(Color.Red.toArgb(), IRect.makeXYWH(0, 0, 40, 500))
    }

    /** The photo screen before anything about the photo is read. */
    private object LoadingPhoto : PhotoComponent {
        override val collections = loaded<PhotoCollection>()

        @Composable
        override fun getUiState(): UiState = UiState()
    }
}