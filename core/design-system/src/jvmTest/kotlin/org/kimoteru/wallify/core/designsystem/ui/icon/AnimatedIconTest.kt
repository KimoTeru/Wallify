package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable

@OptIn(ExperimentalTestApi::class)
class AnimatedIconTest {

    @Test
    fun iconOfAPressedControlMovesAndComesBack() = iconTest(content = { Control() }) {
        onNodeWithTag(OUTER).performClick()
        mainClock.advanceTimeBy(HALFWAY)

        assertFalse(isArrowInPlace(OUTER_ICON))
        mainClock.advanceTimeBy(LONG)
        assertTrue(isArrowInPlace(OUTER_ICON))
    }

    @Test
    fun iconMovesUnderThePointer() = iconTest(content = { Control() }) {
        onNodeWithTag(OUTER).performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(HALFWAY)

        assertFalse(isArrowInPlace(OUTER_ICON))
    }

    @Test
    fun iconOfAControlInsideStaysWhenTheOuterOneIsPressed() = iconTest(
        content = { Control { Control(tag = INNER, iconTag = INNER_ICON) } }
    ) {
        onNodeWithTag(OUTER).performMouseInput { click(topLeft) }
        mainClock.advanceTimeBy(HALFWAY)

        assertTrue(isArrowInPlace(INNER_ICON))
    }

    @Test
    fun iconStaysWhenTheReactionToAPressIsOff() = iconTest(
        motion = AppMotion(isEnabledPresses = false),
        content = { Control() }
    ) {
        onNodeWithTag(OUTER).performClick()
        mainClock.advanceTimeBy(HALFWAY)

        assertTrue(isArrowInPlace(OUTER_ICON))
    }

    @Test
    fun iconMovesWhenItBecomesActive() {
        var isActive by mutableStateOf(false)

        iconTest(content = { TestIcon(isActive = isActive) }) {
            isActive = true
            mainClock.advanceTimeBy(HALFWAY)

            assertFalse(isArrowInPlace(OUTER_ICON))
        }
    }

    /** A transition of screens ends with the screen moved to another place of the tree: nothing new is shown then. */
    @Test
    fun movedIconIsNotDrawnAnew() {
        var isMoved by mutableStateOf(false)

        iconTest(
            content = {
                val icon = remember {
                    movableContentOf { AppIcon(modifier = Modifier.testTag(OUTER_ICON), icon = AppIcons.Check) }
                }
                if (isMoved) Row { icon() } else Column { icon() }
            }
        ) {
            mainClock.advanceTimeBy(LONG)
            val drawn = inkOfTheIcon()
            assertTrue(drawn > 0)

            isMoved = true
            repeat(3) { mainClock.advanceTimeByFrame() }

            assertEquals(drawn, inkOfTheIcon())
        }
    }

    private fun ComposeUiTest.inkOfTheIcon(): Int {
        val pixels = onNodeWithTag(OUTER_ICON).captureToImage().toPixelMap()
        val background = pixels[0, 0]

        return (0 until pixels.width).sumOf { x -> (0 until pixels.height).count { y -> pixels[x, y] != background } }
    }

    @Test
    fun loopingIconMovesUntilTheWorkIsOver() {
        var isLooping by mutableStateOf(false)

        iconTest(content = { TestIcon(isLooping = isLooping) }) {
            isLooping = true
            mainClock.advanceTimeBy(LOOPS)
            assertFalse(isArrowInPlace(OUTER_ICON))

            isLooping = false
            mainClock.advanceTimeBy(LONG)
            assertTrue(isArrowInPlace(OUTER_ICON))
        }
    }

    private fun iconTest(
        motion: AppMotion = AppMotion(),
        content: @Composable () -> Unit,
        block: ComposeUiTest.() -> Unit
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { AppTheme(motion = motion) { content() } }
        mainClock.advanceTimeByFrame()

        block()
    }

    /** Halfway the arrow is out of the icon. The tint and the scale of a pressed control do not hide that. */
    private fun ComposeUiTest.isArrowInPlace(tag: String): Boolean {
        val map = onNodeWithTag(tag, useUnmergedTree = true).captureToImage().toPixelMap()

        return map[map.width / 2, map.height / 3].alpha > 0.5f
    }

    @Composable
    private fun Control(
        tag: String = OUTER,
        iconTag: String = OUTER_ICON,
        content: @Composable () -> Unit = {}
    ) {
        Row(modifier = Modifier.testTag(tag).debouncedClickable().padding(20.dp)) {
            TestIcon(tag = iconTag)
            content()
        }
    }

    @Composable
    private fun TestIcon(tag: String = OUTER_ICON, isActive: Boolean = false, isLooping: Boolean = false) {
        AppIcon(
            modifier = Modifier.testTag(tag),
            icon = AppIcons.Download,
            isActive = isActive,
            isLooping = isLooping
        )
    }

    private companion object {
        const val OUTER = "outer"
        const val OUTER_ICON = "outerIcon"
        const val INNER = "inner"
        const val INNER_ICON = "innerIcon"
        const val HALFWAY = 170L
        const val LONG = 2_000L
        const val LOOPS = 3_340L
    }
}