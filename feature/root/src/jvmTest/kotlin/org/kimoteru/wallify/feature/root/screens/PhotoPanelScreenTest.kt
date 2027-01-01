package org.kimoteru.wallify.feature.root.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PhotoPanelScreenTest {

    private val landscape = TestWindow.entries.filter { window -> window.isLandscape }

    private val phones = listOf(TestWindow.Short, TestWindow.SmallPhoneLandscape)

    @Test
    fun phoneOnItsSideShowsThePhotoFirst() = phones.forEach { window ->
        screenTest(window = window, screen = { SampleScreens.Photo() }) {
            onAllNodes(hasText(PANEL_BUTTON)).assertCountEquals(0)

            press(SHOW)
            control(PANEL_BUTTON).assertIsDisplayed()
        }
    }

    @Test
    fun largerWindowShowsTheDetailsToo() = (landscape - phones.toSet()).forEach { window ->
        screenTest(window = window, screen = { SampleScreens.Photo() }) {
            control(PANEL_BUTTON).assertIsDisplayed()
        }
    }

    @Test
    fun hiddenPanelLeavesTheWholeWindowToThePhoto() = landscape.forEach { window ->
        panelTest(window) {
            val beside = photoColumns()

            press(HIDE)

            val alone = photoColumns()
            onAllNodes(hasText(PANEL_BUTTON)).assertCountEquals(0)
            assertTrue(alone.count() > beside.count(), "$window: $beside, $alone")
            assertTrue(abs(alone.first + alone.last + 1 - window.width) <= ROUNDING_PX, "$window: $alone")
        }
    }

    @Test
    fun zoomButtonsStandInTheMiddleOfThePhoto() = landscape.forEach { window ->
        panelTest(window) {
            press(HIDE)

            val zoom = control(WHOLE_PHOTO).getUnclippedBoundsInRoot()
            assertEquals(window.width / 2, (zoom.left + zoom.width / 2).value, ROUNDING_PX, "$window")
        }
    }

    @Test
    fun hiddenPanelComesBackToItsPlace() = landscape.forEach { window ->
        panelTest(window) {
            val panel = control(PANEL_BUTTON).getUnclippedBoundsInRoot()
            val photo = photoColumns()

            press(HIDE)
            press(SHOW)

            assertEquals(panel, control(PANEL_BUTTON).getUnclippedBoundsInRoot(), "$window")
            assertEquals(photo, photoColumns(), "$window")
        }
    }

    /** The panel is hidden and shown by the same button: it must never leave the window or cover another one. */
    @Test
    fun buttonOfThePanelStaysInReach() = landscape.forEach { window ->
        panelTest(window) {
            listOf(HIDE, SHOW).forEach { name ->
                val button = control(name).getUnclippedBoundsInRoot()
                val back = control("Back").getUnclippedBoundsInRoot()

                control(name).assertIsDisplayed()
                assertTrue(button.left > back.right && button.right <= Dp(window.width), "$window $name: $button")
                press(name)
            }
        }
    }

    @Test
    fun uprightWindowHasNothingToHide() = (TestWindow.entries - landscape.toSet()).forEach { window ->
        screenTest(window = window, screen = { SampleScreens.Photo() }) {
            onAllNodes(hasContentDescription(HIDE) or hasContentDescription(SHOW)).assertCountEquals(0)
        }
    }

    /** Starts with the open panel in any window. */
    private fun panelTest(window: TestWindow, block: SkikoComposeUiTest.() -> Unit) =
        screenTest(window = window, screen = { SampleScreens.Photo() }) {
            if (window in phones) press(SHOW)
            block()
        }

    /** The columns of the window taken by the photo, on a line that no button crosses. */
    private fun SkikoComposeUiTest.photoColumns(): IntRange {
        val pixels = onRoot().captureToImage().toPixelMap()
        val columns = (0 until pixels.width).filter { x -> pixels[x, pixels.height / 2] == PhotoColor }

        return columns.first()..columns.last()
    }

    private companion object {
        const val HIDE = "Hide the details"
        const val SHOW = "Show the details"
        const val PANEL_BUTTON = "Set as wallpaper"
        const val WHOLE_PHOTO = "100%"
        const val ROUNDING_PX = 1f
        val PhotoColor = Color(SampleScreens.PHOTO_COLOR)
    }
}