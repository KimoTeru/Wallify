package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScrollIndicatorScreenTest {

    private val photos = List(60) { index -> card("p$index", "Author $index") }

    @Test
    fun settingsShowHowMuchIsLeft() = TestWindow.entries.forEach { window ->
        screenTest(window = window, screen = { SampleScreens.Settings() }) {
            val resting = indicatorPixels()
            scroll()

            assertTrue(indicatorPixels() > resting, "$window")
        }
    }

    @Test
    fun photoGridHasNoIndicator() {
        val screens = mapOf<String, @Composable () -> Unit>(
            "feed" to { SampleScreens.Feed(cards = photos) },
            "topics" to { SampleScreens.Topics(cards = photos) },
            "random" to { SampleScreens.Random(cards = photos) },
            "collections" to {
                SampleScreens.Collections(cards = List(60) { index -> collectionCard("c$index", "Collection $index") })
            },
            "collection" to { SampleScreens.Collection(cards = photos) },
            "profile" to { SampleScreens.Profile(cards = photos) }
        )

        screens.forEach { (name, screen) ->
            screenTest(screen = screen) {
                scroll()

                assertTrue(indicatorPixels() < SHORTEST_PX, name)
            }
        }
    }

    /** The indicator waits by the real clock, so this is seen once and not in every window. */
    @Test
    fun indicatorGoesAfterTheScroll() = screenTest(screen = { SampleScreens.Settings() }) {
        val resting = indicatorPixels()
        scroll()
        assertTrue(indicatorPixels() > resting)

        mainClock.autoAdvance = true
        waitUntil(timeoutMillis = 5_000L) { indicatorPixels() == resting }
    }

    private fun SkikoComposeUiTest.scroll() {
        mainClock.autoAdvance = false
        onRoot().performMouseInput {
            moveTo(Offset(centerX, centerY))
            scroll(WHEEL_TURN)
        }
        repeat(SCROLL_FRAMES) { mainClock.advanceTimeByFrame() }
    }

    /** How many light pixels the line of the indicator has more than the one beside it, which it does not cover. */
    private fun SkikoComposeUiTest.indicatorPixels(): Int {
        val pixels = onRoot().captureToImage().toPixelMap()
        fun lightPixels(x: Int): Int = (0 until pixels.height).count { y -> pixels[x, y].luminance() > LIGHT }

        return lightPixels(pixels.width - INDICATOR_PX) - lightPixels(pixels.width - BESIDE_PX)
    }

    private companion object {
        const val WHEEL_TURN = 3f
        const val SCROLL_FRAMES = 12
        const val INDICATOR_PX = 6
        const val BESIDE_PX = 10
        const val LIGHT = 0.9f

        /** The round end of a chip has a few light pixels too, the indicator is never shorter than 24. */
        const val SHORTEST_PX = 20
    }
}