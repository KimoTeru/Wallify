package org.kimoteru.wallify.feature.root.benchmark

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.BenchmarkMode
import kotlinx.benchmark.BenchmarkTimeUnit
import kotlinx.benchmark.Mode
import kotlinx.benchmark.OutputTimeUnit
import kotlinx.benchmark.Param
import kotlinx.benchmark.Scope
import kotlinx.benchmark.Setup
import kotlinx.benchmark.State
import kotlinx.benchmark.TearDown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.feature.root.screens.SampleScreens
import org.kimoteru.wallify.feature.root.screens.card
import org.kimoteru.wallify.feature.root.screens.collectionCard

private const val WIDTH = 1300
private const val HEIGHT = 900
private const val FRAME_NANOS = 16_666_667L
private const val CARDS = 200

/** Frames before the measured ones: the list is loaded and the screen has come in. */
private const val SETTLING_FRAMES = 60

/** Frames in one direction, so the scroll never stands at an end of the list. */
private const val FRAMES_ONE_WAY = 40

/** The wheel turns over the panel of a photo: over the photo itself it would enlarge it. */
private const val FROM_THE_EDGE = 200f

/**
 * How long a screen works on its first frame and on every frame of a scroll: composition, layout and drawing by the
 * processor. The scene has no window, so the graphics card, the blur and the loading of pictures are not in the
 * numbers: those are measured by the Android benchmark on a phone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(BenchmarkTimeUnit.MILLISECONDS)
open class ScreenBenchmark {

    @Param("Auth", "Feed", "Topics", "Random", "Photo", "Collections", "Collection", "Profile", "Settings")
    var screen: String = "Feed"

    private val photos = List(CARDS) { index -> card("p$index", "Jane Example") }
    private val collections = List(CARDS) { index -> collectionCard("c$index", "Collection $index") }

    private lateinit var scrolled: ImageComposeScene
    private var frame = 0

    @Setup
    fun open() {
        // Paging hands its lists over on the main thread, and there is no window with one here.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        scrolled = scene()
        repeat(SETTLING_FRAMES) { scrolled.nextFrame() }

        // A list that stands still gives a beautiful number about nothing.
        val before = scrolled.picture()
        repeat(FRAMES_ONE_WAY) { scrollFrame() }
        check(screen == "Auth" || !before.contentEquals(scrolled.picture())) { "The screen $screen has not scrolled" }
    }

    @TearDown
    fun close() {
        scrolled.close()
        Dispatchers.resetMain()
    }

    @Benchmark
    fun firstFrame(): Int {
        val opened = scene()

        return opened.render().use { image -> image.width }.also { opened.close() }
    }

    @Benchmark
    fun scrollFrame(): Int {
        val direction = if ((frame / FRAMES_ONE_WAY) % 2 == 0) 1f else -1f
        scrolled.sendPointerEvent(
            eventType = PointerEventType.Scroll,
            position = Offset(WIDTH - FROM_THE_EDGE, HEIGHT / 2f),
            scrollDelta = Offset(0f, direction)
        )

        return scrolled.nextFrame()
    }

    private fun ImageComposeScene.nextFrame(): Int = render(FRAME_NANOS * frame++).use { image -> image.width }

    private fun ImageComposeScene.picture(): ByteArray =
        render(FRAME_NANOS * frame).use { image -> checkNotNull(image.encodeToData()).bytes }

    private fun scene() = ImageComposeScene(width = WIDTH, height = HEIGHT) {
        AppTheme(languageTag = "en") {
            CompositionLocalProvider(LocalGlassLook provides GlassLook(material = GlassMaterial.Plain)) { Screen() }
        }
    }

    @Composable
    private fun Screen() {
        when (screen) {
            "Auth" -> SampleScreens.Auth()
            "Feed" -> SampleScreens.Feed(cards = photos)
            "Topics" -> SampleScreens.Topics(cards = photos)
            "Random" -> SampleScreens.Random(cards = photos)
            "Photo" -> SampleScreens.Photo()
            "Collections" -> SampleScreens.Collections(cards = collections)
            "Collection" -> SampleScreens.Collection(cards = photos)
            "Profile" -> SampleScreens.Profile(cards = photos)
            "Settings" -> SampleScreens.Settings()
            else -> error("There is no screen $screen")
        }
    }
}