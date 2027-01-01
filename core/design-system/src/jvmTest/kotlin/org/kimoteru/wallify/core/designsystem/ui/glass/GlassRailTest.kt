package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.movingTest
import org.kimoteru.wallify.core.designsystem.picture
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCamera
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource

@OptIn(ExperimentalTestApi::class)
class GlassRailTest {

    private val items = listOf("Feed", "Random", "Settings").map { name -> GlassNavItem({ IconCamera() }, name) }
    private val button = Rect(left = 0f, top = 244f, right = 56f, bottom = 300f)

    @Test
    fun panelGrowsOutOfTheButtonAndGoesBackIntoIt() = GlassMaterial.entries.forEach { material ->
        var isExpanded by mutableStateOf(false)

        movingTest(content = { Rail(material = material, isExpanded = isExpanded) }) {
            val covered = { picture("rail").count { color -> color != Color.Red } }
            repeat(SETTLING_FRAMES) { mainClock.advanceTimeByFrame() }
            val folded = covered()

            isExpanded = true
            mainClock.advanceTimeBy(HALF_MILLIS)
            val half = covered()
            mainClock.advanceTimeBy(WHOLE_MILLIS)
            val whole = covered()
            assertTrue(folded < half && half < whole, "$material: $folded, $half, $whole")

            isExpanded = false
            mainClock.advanceTimeBy(HALF_MILLIS)
            assertTrue(covered() in (folded + 1)..<whole, "$material goes back")
            mainClock.advanceTimeBy(WHOLE_MILLIS)
            assertEquals(folded, covered(), "$material is folded")
        }
    }

    @Test
    fun rowOfTheUnfoldedPanelIsPressed() = GlassMaterial.entries.forEach { material ->
        val selected = mutableListOf<Int>()

        componentTest(content = { Rail(material = material, isExpanded = true, onSelect = { selected += it }) }) {
            waitForIdle()
            press("Random")

            assertEquals(listOf(1), selected, "$material")
        }
    }

    @Test
    fun shapeStartsAsTheButtonAndEndsAsThePanel() {
        assertEquals(RoundRect(button, CornerRadius(28f)), shape(progress = 0f))
        assertEquals(RoundRect(Rect(0f, 0f, 220f, 300f), CornerRadius(20f)), shape(progress = 1f))
    }

    @Test
    fun buttonIsAtTheOtherSideOfARightToLeftPanel() {
        val mirrored = button.translate(translateX = 164f, translateY = 0f)

        assertEquals(mirrored, shape(progress = 0f, direction = LayoutDirection.Rtl).let { shown ->
            Rect(shown.left, shown.top, shown.right, shown.bottom)
        })
    }

    private fun shape(progress: Float, direction: LayoutDirection = LayoutDirection.Ltr): RoundRect {
        val outline = OpeningShape(progress = progress, buttonSize = 56.dp, panelCorner = 20.dp)
            .createOutline(Size(width = 220f, height = 300f), direction, Density(1f))

        return assertIs<Outline.Rounded>(outline).roundRect
    }

    @Composable
    private fun Rail(material: GlassMaterial, isExpanded: Boolean, onSelect: (Int) -> Unit = {}) {
        CompositionLocalProvider(LocalGlassLook provides GlassLook(material = material)) {
            BlurHost {
                Box(modifier = Modifier.testTag("rail").fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize().blurSource().background(Color.Red))

                    GlassRail(
                        modifier = Modifier.align(Alignment.BottomStart),
                        isExpanded = isExpanded,
                        items = items,
                        selectedIndex = 0,
                        onSelect = onSelect
                    )
                }
            }
        }
    }

    private companion object {
        const val SETTLING_FRAMES = 3
        const val HALF_MILLIS = 150L
        const val WHOLE_MILLIS = 400L
    }
}