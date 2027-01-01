package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.icon.IconDownload
import org.kimoteru.wallify.core.designsystem.ui.glass.ButtonProgress
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle

@OptIn(ExperimentalTestApi::class)
class ButtonProgressTest {

    private var share by mutableFloatStateOf(0f)

    @Test
    fun labelStandsStillWhileThePercentsGrow() = buttonTest {
        val places = listOf(1, 9, 10, 11, 40, 99, 100).map { percent ->
            share = percent / 100f
            waitForIdle()

            onNodeWithText(labelOf(share), useUnmergedTree = true).getUnclippedBoundsInRoot().left
        }

        assertEquals(1, places.distinct().size, "The label moved: $places")
    }

    @Test
    fun fillChangesTheColorOfTheLettersItHasPassed() = buttonTest {
        share = 0.5f
        waitForIdle()

        val pixels = onNodeWithText(labelOf(share), useUnmergedTree = true).captureToImage().toPixelMap()
        val row = { x: Int -> (0 until pixels.height).map { y -> pixels[x, y].luminance() } }
        val left = (0 until pixels.width / 4).flatMap(row)
        val right = (pixels.width * 3 / 4 until pixels.width).flatMap(row)

        // The dark theme: black letters on the white fill, white letters on the dark rest.
        assertTrue(left.max() > LIGHT && left.min() < DARK)
        assertTrue(right.max() > LIGHT && right.average() < 0.5)
    }

    /** The label with a stage and the one without it are drawn by different code, swapped while on screen. */
    @Test
    fun labelSurvivesTheStageComingAndGoing() {
        var stage: String? by mutableStateOf(null)

        screenTest(
            screen = { GlassButton(text = "Download ${stage.orEmpty()}", stage = stage, onClick = {}) }
        ) {
            listOf("running", null, "saving", null).forEach { next ->
                stage = next
                waitForIdle()

                onNodeWithText("Download ${next.orEmpty()}", useUnmergedTree = true).assertExists()
            }
        }
    }

    /** Running back from full to nothing, the fill would look like progress lost. */
    @Test
    fun fullButtonFadesOutEverywhereAtOnceWhenTheWorkStarts() {
        var progress: ButtonProgress? by mutableStateOf(null)

        screenTest(
            screen = {
                GlassButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Download",
                    style = GlassButtonStyle.Solid,
                    icon = { IconDownload() },
                    progress = progress,
                    stage = progress != null,
                    onClick = {}
                )
            }
        ) {
            waitForIdle()
            mainClock.autoAdvance = false
            progress = ButtonProgress.Share(0f)

            val way = List(20) {
                mainClock.advanceTimeBy(16)
                val pixels = onRoot().captureToImage().toPixelMap()
                pixels[EDGE, MIDDLE].luminance() to pixels[pixels.width - EDGE, MIDDLE].luminance()
            }

            assertTrue(way.all { (left, right) -> abs(left - right) < 0.02f }, "The fill ran: $way")
            assertTrue(way.first().first > LIGHT && way.last().first < 0.5f, "The fill stayed: $way")
        }
    }

    private fun buttonTest(block: SkikoComposeUiTest.() -> Unit) = screenTest(
        screen = {
            GlassButton(
                modifier = Modifier.fillMaxWidth(),
                text = labelOf(share),
                style = GlassButtonStyle.Solid,
                progress = ButtonProgress.Share(share),
                stage = "running",
                onClick = {}
            )
        },
        block = block
    )

    private fun labelOf(share: Float): String = "Downloading ${(share * 100).roundToInt()}%"

    private companion object {
        const val LIGHT = 0.8f
        const val DARK = 0.1f

        /** Points of the button beside its label. */
        const val EDGE = 40
        const val MIDDLE = 24
    }
}