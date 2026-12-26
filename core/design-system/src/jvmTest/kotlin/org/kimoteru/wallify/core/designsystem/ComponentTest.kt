package org.kimoteru.wallify.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** Longer than the debounce of the app's clicks: a quicker second press is dropped on purpose. */
private const val PRESS_PAUSE_MILLIS = 320L

/** Draws a component in the theme of the app, in English, in a place of the size of a phone. */
@OptIn(ExperimentalTestApi::class)
internal fun componentTest(content: @Composable () -> Unit, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
    setContent {
        AppTheme(languageTag = "en") {
            Box(modifier = Modifier.size(width = 400.dp, height = 800.dp)) { content() }
        }
    }

    block()
}

/** The same with the clock in the hands of the test: endless animations stand still while the clock moves by itself. */
@OptIn(ExperimentalTestApi::class)
internal fun movingTest(content: @Composable () -> Unit, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
    mainClock.autoAdvance = false
    setContent {
        AppTheme(languageTag = "en") {
            Box(modifier = Modifier.size(width = 400.dp, height = 800.dp)) { content() }
        }
    }
    mainClock.advanceTimeByFrame()

    block()
}

/** What is drawn under [tag], to be compared with another moment or another look of it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.picture(tag: String): List<Color> {
    val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()

    return (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { x -> pixels[x, y] } }
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.control(name: String): SemanticsNodeInteraction =
    onNode(hasClickAction() and (hasText(name) or hasContentDescription(name)))

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.press(name: String) {
    Thread.sleep(PRESS_PAUSE_MILLIS)
    control(name).performClick()
    waitForIdle()
}