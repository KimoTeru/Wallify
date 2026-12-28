package org.kimoteru.wallify.core.designsystem.ui.image

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.SuccessResult
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** The small image is red, the large one is blue, the color of the photo is green: green on the way is a flash. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class ProgressiveAsyncImageTest {

    private val answers = mapOf(LOW, LOW_AGAIN, HIGH, HIGHER).mapValues { CompletableDeferred<Unit>() }
    private val requests = mutableListOf<String>()

    private val imageLoader = ImageLoader.Builder(PlatformContext.INSTANCE)
        .memoryCache { MemoryCache.Builder().maxSizeBytes(1_000_000).build() }
        .components {
            add(
                Interceptor { chain ->
                    val url = chain.request.data as String
                    requests += url
                    answers.getValue(url).await()
                    SuccessResult(image(url), chain.request, DataSource.NETWORK)
                }
            )
        }
        .build()

    private var lowUrl by mutableStateOf(LOW.first)
    private var highUrl by mutableStateOf(HIGH.first)
    private var isSettled = false

    @AfterTest
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun largeImageSlowlyTakesThePlaceOfTheSmallOne() = imageTest {
        show(LOW.first)
        assertEquals(Color.Red, shownColor())

        answers.getValue(HIGH.first).complete(Unit)
        val way = List(FRAMES) {
            mainClock.advanceTimeBy(STEP)
            shownColor()
        }

        assertTrue(way.all { color -> color.green < NOTHING }, "the color of the photo is seen: $way")
        assertTrue(way.zipWithNext().all { (one, next) -> next.blue - one.blue < JUMP }, "a jump: $way")
        assertEquals(Color.Blue, way.last())
    }

    @Test
    fun imageInMemoryStandsInForTheSmallOne() {
        imageLoader.memoryCache?.set(MemoryCache.Key(PLACEHOLDER), MemoryCache.Value(image(LOW.first)))

        imageTest {
            assertEquals(Color.Red, shownColor())
            assertFalse(LOW.first in requests)
        }
    }

    @Test
    fun shownImageStaysWhileAnotherQualityLoads() = imageTest {
        show(LOW.first)
        show(HIGH.first)

        highUrl = HIGHER.first
        mainClock.advanceTimeBy(LONG)
        assertEquals(Color.Blue, shownColor())

        show(HIGHER.first)
        assertEquals(Color.White, shownColor())
    }

    /** The same photo has other addresses in the answer its own screen gets. */
    @Test
    fun shownImageStaysWhenBothAddressesChange() = imageTest {
        show(LOW.first)
        show(HIGH.first)

        lowUrl = LOW_AGAIN.first
        highUrl = HIGHER.first
        mainClock.advanceTimeBy(LONG)

        assertEquals(Color.Blue, shownColor())
        assertFalse(LOW_AGAIN.first in requests)
    }

    /** The splash waits for the photo of the day, and without a network it never comes. */
    @Test
    fun imageThatFailedIsSettledToo() = imageTest {
        answers.getValue(LOW.first).completeExceptionally(IllegalStateException("no network"))
        mainClock.advanceTimeBy(LONG)
        assertFalse(isSettled)

        answers.getValue(HIGH.first).completeExceptionally(IllegalStateException("no network"))
        mainClock.advanceTimeBy(LONG)
        assertTrue(isSettled)
    }

    private fun imageTest(block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        SingletonImageLoader.setUnsafe(imageLoader)
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                ProgressiveAsyncImage(
                    modifier = Modifier.testTag(TAG).size(20.dp),
                    color = Color.Green,
                    lowUrl = lowUrl,
                    highUrl = highUrl,
                    placeholderKey = PLACEHOLDER,
                    photoKey = "photo",
                    onSettled = { isSettled = true }
                )
            }
        }
        mainClock.advanceTimeBy(STEP)

        block()
    }

    private fun ComposeUiTest.show(url: String) {
        answers.getValue(url).complete(Unit)
        mainClock.advanceTimeBy(LONG)
    }

    private fun ComposeUiTest.shownColor(): Color = onNodeWithTag(TAG).captureToImage().toPixelMap()[10, 10]

    private fun image(url: String) =
        ColorImage(mapOf(LOW, HIGH, HIGHER).getValue(url).toArgb(), width = 10, height = 10)

    private companion object {
        val LOW = "low" to Color.Red
        val LOW_AGAIN = "low?again" to Color.Red
        val HIGH = "high" to Color.Blue
        val HIGHER = "higher" to Color.White
        const val PLACEHOLDER = "list"
        const val TAG = "image"
        const val STEP = 50L
        const val LONG = 1_500L
        const val FRAMES = 20
        const val NOTHING = 0.02f
        const val JUMP = 0.2f
    }
}