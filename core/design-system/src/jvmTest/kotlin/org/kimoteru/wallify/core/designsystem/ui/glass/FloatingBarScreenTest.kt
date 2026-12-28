package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.picture
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost

/**
 * The bar of a tab lies on glass over the middle of its list, whatever happens to the tab. Under it are black and white
 * stripes: without the glass they are seen as they are, with it nothing of them is black and white.
 */
@OptIn(ExperimentalTestApi::class)
class FloatingBarScreenTest {

    private val stripes = listOf(Color.Black, Color.White)
    private var look by mutableStateOf(GlassLook())
    private var isShown by mutableStateOf(true)
    private var isDarkTheme by mutableStateOf(true)
    private var barHeight by mutableStateOf(BAR)
    private var window by mutableStateOf(DpSize(width = 160.dp, height = 240.dp))
    private lateinit var list: LazyListState

    @Test
    fun barComesOnGlassAndLeavesItAtTheTop() = everyGlass {
        val start = picture(BAR_TAG)

        reveal()
        assertGlass("in the middle")

        repeat(3) { drag(from = 60f, to = 230f) }
        assertEquals(start, picture(BAR_TAG), "at the top")
    }

    @Test
    fun barKeepsItsGlassWhenTheTabIsOpenedAgain() = everyGlass {
        reveal()

        repeat(3) { visit ->
            reopen()
            assertGlass("visit $visit")
        }
    }

    /** The bar was away when the tab was left: it is still away, and the first move up brings it on its glass. */
    @Test
    fun barAwayFromTheScreenIsStillAwayInTheTabOpenedAgain() = everyGlass {
        drag(from = 230f, to = 30f)
        assertAway("before")

        reopen()
        assertAway("after")

        drag(from = 100f, to = 200f)
        assertGlass("back")
    }

    /** The user chooses another glass in the settings, with the tab open or closed. */
    @Test
    fun barTakesTheGlassChosenAMomentAgo() = Glasses.forEach { from ->
        (Glasses - from).forEach { to ->
            barTest(from) {
                reveal()

                look = to
                waitForIdle()
                assertGlass("$from to $to")

                isShown = false
                look = from
                waitForIdle()
                isShown = true
                waitForIdle()
                assertGlass("back to $from in a closed tab")
            }
        }
    }

    @Test
    fun barKeepsItsGlassInTheOtherTheme() = everyGlass {
        reveal()

        isDarkTheme = false
        waitForIdle()
        assertGlass("by day")

        reopen()
        assertGlass("by day, opened again")
    }

    /** A larger font or one more row of filters. The glass must be as high as the bar, or its end is bare. */
    @Test
    fun glassGrowsWithTheBar() = everyGlass {
        reveal()

        listOf(BAR * 2, BAR / 2, BAR).forEach { height ->
            barHeight = height
            waitForIdle()
            assertGlass("$height high")
        }

        isShown = false
        barHeight = BAR * 2
        waitForIdle()
        isShown = true
        waitForIdle()
        assertGlass("grown while the tab was closed")
    }

    /** A phone is turned, a window is made larger and smaller. */
    @Test
    fun barKeepsItsGlassInAWindowOfAnotherSize() = everyGlass {
        reveal()

        listOf(DpSize(300.dp, 160.dp), DpSize(120.dp, 300.dp), DpSize(160.dp, 240.dp)).forEach { size ->
            window = size
            waitForIdle()
            assertGlass("$size")
        }
    }

    /** The user is in a hurry: the tab is closed and opened in the middle of the way of the bar. */
    @Test
    fun barStoppedHalfwayIsOnGlassInTheTabOpenedAgain() = everyGlass {
        drag(from = 230f, to = 30f)
        mainClock.autoAdvance = false
        onRoot().performTouchInput { swipe(Offset(80f, 100f), Offset(80f, 130f), durationMillis = 100) }
        isShown = false
        mainClock.advanceTimeByFrame()
        isShown = true
        mainClock.autoAdvance = true
        waitForIdle()

        drag(from = 100f, to = 200f)
        assertGlass("after a hurry")
    }

    /** Nobody has dragged the list: it was moved by a press or another list took its place. */
    @Test
    fun listMovedWithoutAFingerIsUnderTheRightBar() = everyGlass {
        val start = picture(BAR_TAG)

        runOnUiThread { runBlocking { list.scrollToItem(ROWS / 2) } }
        waitForIdle()
        assertGlass("moved to the middle")

        runOnUiThread { runBlocking { list.scrollToItem(0) } }
        waitForIdle()
        assertEquals(start, picture(BAR_TAG), "moved to the top")
    }

    /** The next tab comes under the red one, which goes away over it. The bar of the red one must not turn blue. */
    @Test
    fun barBlursOnlyItsOwnScreen() = Glasses.filter { it.material != GlassMaterial.Plain }.forEach { glass ->
        look = glass
        var isNextShown by mutableStateOf(false)
        componentTest(
            content = {
                Host {
                    if (isNextShown) Screen(listOf(Color.Blue), firstRow = ROWS / 2, tag = "next")
                    Screen(listOf(Color.Red), firstRow = ROWS / 2)
                }
            }
        ) {
            waitForIdle()
            isNextShown = true
            waitForIdle()

            val middle = picture(BAR_TAG).let { colors -> colors[colors.size / 2] }
            assertTrue(middle.red > middle.blue, "$glass: $middle")
        }
    }

    private fun everyGlass(block: ComposeUiTest.() -> Unit) = Glasses.forEach { glass -> barTest(glass, block) }

    private fun barTest(glass: GlassLook, block: ComposeUiTest.() -> Unit) {
        look = glass
        isShown = true
        isDarkTheme = true
        barHeight = BAR
        window = DpSize(width = 160.dp, height = 240.dp)

        componentTest(
            content = {
                val tabs = rememberSaveableStateHolder()
                AppTheme(isDarkTheme = isDarkTheme, languageTag = "en") {
                    Host { if (isShown) tabs.SaveableStateProvider("list") { Screen(stripes) } }
                }
            },
            block = block
        )
    }

    /** Far down the list and a little back: the bar is on screen over the stripes. */
    private fun ComposeUiTest.reveal() {
        drag(from = 230f, to = 30f)
        drag(from = 100f, to = 230f)
    }

    private fun ComposeUiTest.drag(from: Float, to: Float) {
        onRoot().performTouchInput { swipe(start = Offset(80f, from), end = Offset(80f, to)) }
        waitForIdle()
    }

    private fun ComposeUiTest.reopen() {
        isShown = false
        waitForIdle()
        isShown = true
        waitForIdle()
    }

    private fun ComposeUiTest.assertGlass(moment: String) {
        assertEquals(0f, onNodeWithTag(BAR_TAG).fetchSemanticsNode().positionInRoot.y, "$look, $moment: not in place")

        val greens = picture(BAR_TAG).map { color -> color.green }
        val contrast = greens.max() - greens.min()
        assertTrue(contrast < MAX_CONTRAST, "$look, $moment: the stripes are seen, $contrast")
    }

    private fun ComposeUiTest.assertAway(moment: String) {
        val bottom = onNodeWithTag(BAR_TAG).fetchSemanticsNode().run { positionInRoot.y + size.height }
        assertTrue(bottom <= 0f, "$look, $moment: the bar is seen")
    }

    @Composable
    private fun Host(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalGlassLook provides look) {
            BlurHost(modifier = Modifier.size(window)) { content() }
        }
    }

    @Composable
    private fun Screen(colors: List<Color>, firstRow: Int = 0, tag: String = BAR_TAG) {
        val state = rememberLazyListState(initialFirstVisibleItemIndex = firstRow)
        SideEffect { list = state }

        FloatingBarScreen(
            scrolledPx = { state.scrolledPx() },
            isBarPinned = false,
            bar = { Box(modifier = Modifier.testTag(tag).fillMaxWidth().height(barHeight)) }
        ) { topPadding ->
            LazyColumn(state = state, contentPadding = PaddingValues(top = topPadding)) {
                items(ROWS) { index ->
                    Box(modifier = Modifier.fillMaxWidth().height(ROW).background(colors[index % colors.size]))
                }
            }
        }
    }

    private companion object {
        const val BAR_TAG = "bar"
        const val ROWS = 400

        /** Bare stripes give 1, and through the clearest glass a little of them is seen. */
        const val MAX_CONTRAST = 0.5f

        val BAR = 40.dp
        val ROW = 4.dp

        /** Every material and the ends of the scales of the user. */
        val Glasses = GlassMaterial.entries.map { material -> GlassLook(material = material) } +
            GlassLook(material = GlassMaterial.Frosted, transparency = 1f) +
            GlassLook(material = GlassMaterial.Liquid, transparency = 0f, blur = 1f, refraction = 1f, highlight = 1f)
    }
}