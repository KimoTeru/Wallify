package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.rememberHazeState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.movingTest
import org.kimoteru.wallify.core.designsystem.picture
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurLevel
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.blurBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.blurContent
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource
import org.kimoteru.wallify.core.designsystem.ui.blur.headerGlass
import org.kimoteru.wallify.core.designsystem.ui.blur.underHeader
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons

/** Black and white stripes under the glass: what is blurred has no pure black and white left. */
@OptIn(ExperimentalTestApi::class)
class GlassTest {

    private val realGlass = listOf(GlassMaterial.Frosted, GlassMaterial.Liquid)

    @Test
    fun glassHidesTheStripesUnderIt() = realGlass.forEach { material ->
        listOf(GlassLevel.Frosted, GlassLevel.Floating, GlassLevel.Panel).forEach { level ->
            componentTest(
                content = {
                    Glass(material) {
                        BlurHost {
                            Stripes(modifier = Modifier.testTag("stripes").blurSource())
                            Box(
                                modifier = Modifier
                                    .testTag("glass")
                                    .size(SIDE)
                                    .glassSurface(level, RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            ) {
                waitForIdle()
                assertTrue(contrast(picture("glass").middle()) < contrast(STRIPES) / 2, "$material $level")
            }
        }
    }

    @Test
    fun newLookComposesAgainOnlyWhoReadsIt() {
        var look by mutableStateOf(GlassLook())
        // Lists in a `val`: a lambda that captures a `var` is new on every composition and nothing would be skipped.
        val readings = mutableListOf<GlassLook>()
        val bystanders = mutableListOf<Unit>()

        componentTest(
            content = {
                CompositionLocalProvider(LocalGlassLook provides look) {
                    LookWatchers(onBystander = { bystanders += Unit }, onReading = { readings += it })
                }
            }
        ) {
            waitForIdle()

            look = look.copy(blur = 1f)
            waitForIdle()

            assertEquals(2 to 1, readings.size to bystanders.size)
        }
    }

    /** A part that does not read the look ([onBystander]) with a part inside it that does ([onReading]). */
    @Composable
    private fun LookWatchers(onBystander: () -> Unit, onReading: (GlassLook) -> Unit) {
        SideEffect(onBystander)
        LookReader(onReading = onReading)
    }

    /** A function of its own, so a read of the look composes again nothing but it. */
    @Composable
    private fun LookReader(onReading: (GlassLook) -> Unit) {
        val look = LocalGlassLook.current
        SideEffect { onReading(look) }
    }

    /** While a tab replaces another one, both are drawn: a screen without a background shows the old one through. */
    @Test
    fun screenHidesTheOneUnderItWithAnyGlass() = GlassMaterial.entries.forEach { material ->
        componentTest(
            content = {
                Glass(material) {
                    Box(modifier = Modifier.testTag("screens").size(SIDE).background(Color.Red)) {
                        BlurHost { Box(modifier = Modifier.size(SIDE).blurSource()) }
                    }
                }
            }
        ) {
            waitForIdle()
            assertTrue(picture("screens").middle().none { it == Color.Red }, "$material")
        }
    }

    @Test
    fun barWithoutRoundCornersIsBlurredToo() = componentTest(
        content = {
            Glass(GlassMaterial.Frosted) {
                GlassBackdrop(backdrop = { Stripes() }) {
                    Box(
                        modifier = Modifier
                            .testTag("glass")
                            .size(SIDE)
                            .glassSurface(GlassLevel.Frosted, RectangleShape)
                    )
                }
            }
        }
    ) {
        waitForIdle()
        assertTrue(contrast(picture("glass").middle()) < contrast(STRIPES) / 2)
    }

    @Test
    fun screenUnderADialogIsBlurredOrOnlyDimmed() = (realGlass + GlassMaterial.Plain).forEach { material ->
        componentTest(
            content = {
                Glass(material) {
                    BlurHost {
                        Stripes(modifier = Modifier.blurSource())
                        Box(modifier = Modifier.testTag("scrim").size(SIDE).blurBackdrop(BlurLevel.Large, alpha = 1f))
                    }
                }
            }
        ) {
            waitForIdle()
            assertTrue(picture("scrim").maxOf { it.red } < 1f, "$material")
        }
    }

    @Test
    fun softenedPictureLosesItsLinesOnlyWithABlur() {
        var material by mutableStateOf(GlassMaterial.Plain)

        componentTest(
            content = {
                Glass(material) {
                    Box(modifier = Modifier.testTag("photo").size(SIDE).blurContent(BlurLevel.Small)) { Stripes() }
                }
            }
        ) {
            assertEquals(contrast(STRIPES), contrast(picture("photo").middle()))

            material = GlassMaterial.Frosted
            waitForIdle()
            assertTrue(contrast(picture("photo").middle()) < contrast(STRIPES))
        }
    }

    /** The list goes out of sight under the header, and the glass of the header shows its soft copy there. */
    @Test
    fun listMeltsAwayUnderTheHeader() = GlassMaterial.entries.forEach { material ->
        componentTest(
            content = {
                Glass(material) {
                    val state = rememberHazeState()
                    Box(modifier = Modifier.testTag("sheet").size(SIDE).background(Color.Red)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .underHeader(state, headerHeight = 60, bottomFade = 8.dp)
                        ) { Stripes() }
                        Box(modifier = Modifier.size(SIDE, 60.dp).headerGlass(state))
                    }
                }
            }
        ) {
            waitForIdle()
            val picture = picture("sheet")
            assertTrue(picture.take(picture.size / 10).none { it == Color.White }, "$material")
            assertTrue(picture.middle().any { it == Color.White }, "$material")
        }
    }

    @Test
    fun edgeIsDrawnOnlyOnTheChosenSides() = LayoutDirection.entries.forEach { direction ->
        fun edge(edges: Set<GlassEdge>): List<Color> {
            var drawn = emptyList<Color>()
            componentTest(
                content = {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Box(
                            modifier = Modifier
                                .testTag("card")
                                .size(SIDE)
                                .background(Color.Blue)
                                .glassSurface(GlassLevel.Sub, RoundedCornerShape(12.dp), edges)
                        )
                    }
                }
            ) { drawn = picture("card") }
            return drawn
        }

        val without = edge(emptySet())
        val sides = GlassEdge.entries.map { side -> edge(setOf(side)) }

        sides.forEach { assertNotEquals(without, it) }
        assertEquals(sides.size, sides.toSet().size)
        assertNotEquals(without, edge(GlassEdge.All))
    }

    @Test
    fun barGetsItsGlassWhenTheScreenIsScrolled() {
        var scrolled by mutableIntStateOf(0)

        componentTest(
            content = {
                Box(modifier = Modifier.testTag("bar").size(SIDE).background(Color.Blue)) {
                    ScrollGlassBar(modifier = Modifier.fillMaxSize(), scrolledPx = { scrolled }) { Text("Title") }
                }
            }
        ) {
            val clear = picture("bar")
            onNodeWithText("Title").assertIsDisplayed()

            scrolled = 1_000
            waitForIdle()
            assertNotEquals(clear, picture("bar"))
        }
    }

    @Test
    fun drawerOpensItsDestinations() {
        var selected by mutableIntStateOf(0)
        val items = listOf("Feed", "Topics", "Settings").map { GlassNavItem(AppIcons.Download, it) }

        componentTest(
            content = {
                GlassDrawer(
                    title = "Wallify",
                    items = items,
                    selectedIndex = selected,
                    footerCount = 1,
                    onSelect = { selected = it }
                ) { Text("Collections") }
            }
        ) {
            listOf("Wallify", "Collections").forEach { onNodeWithText(it).assertIsDisplayed() }

            press("Topics")
            assertEquals(1, selected)

            press("Settings")
            assertEquals(2, selected)
        }
    }

    @Test
    fun endlessWorkOfAButtonMoves() = movingTest(
        content = {
            Column {
                GlassButton(modifier = Modifier.testTag("wide"), text = "Wait", progress = ButtonProgress.Endless) {}
                GlassIconButton(
                    modifier = Modifier.testTag("round"),
                    icon = AppIcons.Download,
                    contentDescription = "Download",
                    progress = ButtonProgress.Endless,
                    onClick = {}
                )
            }
        }
    ) {
        mainClock.advanceTimeBy(1_500)
        val before = listOf("wide", "round").map { picture(it) }
        mainClock.advanceTimeBy(300)

        listOf("wide", "round").forEachIndexed { index, tag -> assertNotEquals(before[index], picture(tag), tag) }
        // The wave of the wide button, the circle in it and the ring of the round one.
        onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(3)
    }

    @Test
    fun colorSamplesArePressed() {
        val pressed = mutableListOf<String>()

        componentTest(
            content = {
                Row {
                    ColorTile(modifier = Modifier.size(40.dp), color = Color.Red, contentDescription = "Red") {
                        pressed += "red"
                    }
                    ColorSwatch(color = Color.Blue, contentDescription = "Blue", selected = false) { pressed += "blue" }
                }
            }
        ) {
            press("Red")
            press("Blue")

            assertEquals(listOf("red", "blue"), pressed)
        }
    }

    /** The dock gets smaller with the scroll, and the button beside it does the same. Its corner stays in place. */
    @Test
    fun actionButtonGetsSmallerWithTheDock() {
        var squeeze by mutableFloatStateOf(0f)
        componentTest(
            content = {
                CompositionLocalProvider(LocalDockSqueeze provides { squeeze }) {
                    GlassActionButton(icon = AppIcons.Add, contentDescription = "New", onClick = {})
                }
            }
        ) {
            val button = { onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot }
            val whole = button()

            squeeze = 1f
            waitForIdle()

            assertTrue(button().width < whole.width && button().height < whole.height)
            assertEquals(whole.bottomRight, button().bottomRight)
        }
    }

    @Composable
    private fun Glass(material: GlassMaterial, content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalGlassLook provides GlassLook(material = material), content = content)
    }

    @Composable
    private fun Stripes(modifier: Modifier = Modifier) {
        Row(modifier = modifier.size(SIDE)) {
            repeat(SIDE.value.toInt() / STRIPE) { index ->
                val color = if (index % 2 == 0) Color.Black else Color.White
                Box(modifier = Modifier.fillMaxHeight().width(STRIPE.dp).background(color))
            }
        }
    }

    /** The tenth in the middle: the edges of a glass have a light of their own. */
    private fun List<Color>.middle(): List<Color> = SIDE.value.toInt().let { side ->
        subList(side * (side / 2), side * (side / 2 + 4)).chunked(side).flatMap { it.subList(side / 3, side * 2 / 3) }
    }

    private fun contrast(colors: List<Color>): Float = colors.maxOf { it.green } - colors.minOf { it.green }

    private companion object {
        val SIDE = 160.dp
        const val STRIPE = 4
        val STRIPES = listOf(Color.Black, Color.White)
    }
}