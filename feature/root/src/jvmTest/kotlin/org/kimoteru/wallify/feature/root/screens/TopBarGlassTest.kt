package org.kimoteru.wallify.feature.root.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import kotlin.test.Test
import kotlin.test.assertFalse
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

/**
 * The bar with the title of every tab over the middle of its list, in the whole app. What a bar does by itself is in
 * `FloatingBarScreenTest`; here it is left and found again: the picture of it must be the same.
 */
@OptIn(ExperimentalTestApi::class)
abstract class TopBarGlassTest(private val glass: GlassMaterial) : AppTest() {

    @Test
    fun barIsTheSameAfterAnotherTab() = everyTab { tab ->
        val left = header()

        (Titles + "All photos" + "Studio" - tab).forEach { other ->
            tapInTheDock(other)
            tapInTheDock(tab)
            waitForHeader(left, "$tab after $other")
        }
    }

    /** Not the bar of the settings: the rows under it show what has been chosen, so its picture is another one. */
    @Test
    fun barIsTheSameAfterTheSettingsAreChanged() = everyTab(Titles - "Settings") { tab ->
        val left = header()

        AnimationSpeed.entries.forEach { speed ->
            tapInTheDock("Studio")
            tapInTheDock("Settings")
            settingsRepository.settings.value = UserSettings(animationSpeed = speed)
            settle()

            tapInTheDock(tab)
            waitForHeader(left, "$tab after $speed")
        }
    }

    private fun everyTab(tabs: List<String> = Titles, block: SkikoComposeUiTest.(tab: String) -> Unit) {
        feedPhotos = List(COPIES) { copy ->
            SampleData.photos.map { photo -> photo.copy(id = "${photo.id}-$copy") }
        }.flatten()
        allCollections = List(COPIES) { copy ->
            SampleData.collections.map { collection -> collection.copy(id = "${collection.id}-$copy") }
        }.flatten()

        appTest(height = LOW_WINDOW, glass = glass) {
            waitForControl(FEED_PHOTO)

            tabs.forEach { tab ->
                tapInTheDock(tab)
                val top = header()
                drag(from = 400f, to = 60f)
                drag(from = 200f, to = 290f)
                assertFalse(top.contentEquals(header()), "$tab is not scrolled")

                block(tab)
            }
        }
    }

    private fun SkikoComposeUiTest.drag(from: Float, to: Float) {
        onRoot().performTouchInput { swipe(start = Offset(8f, from), end = Offset(8f, to)) }
        settle()
    }

    private fun SkikoComposeUiTest.waitForHeader(left: IntArray, name: String) =
        waitUntil("$glass: the bar of $name", TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            left.contentEquals(header())
        }

    /** Only the bar: the dock below shows where the mouse is. */
    private fun SkikoComposeUiTest.header(): IntArray =
        onRoot().captureToImage().toPixelMap().buffer.copyOf(TestWindow.Phone.width.toInt() * BAR)

    /** The dock lies over the screens, which may have a control of the same name. */
    private fun SkikoComposeUiTest.tapInTheDock(tab: String) {
        forgetLastPress()
        onAllNodes(hasClickAction() and (hasText(tab) or hasContentDescription(tab))).onLast().performClick()
        settle()
    }

    private companion object {
        val Titles = listOf("Curated", "Collections", "Random", "Settings")
        const val COPIES = 6
        const val LOW_WINDOW = 480f
        const val BAR = 60
    }
}

/** A class per glass: they run in processes of their own at the same time. */
class PlainTopBarTest : TopBarGlassTest(GlassMaterial.Plain)

class FrostedTopBarTest : TopBarGlassTest(GlassMaterial.Frosted)

class LiquidTopBarTest : TopBarGlassTest(GlassMaterial.Liquid)