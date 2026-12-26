package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption

/** Window sizes the screens are tested in, in dp: a phone, a tablet, a computer and a phone on its side. */
internal enum class TestWindow(val width: Float, val height: Float) {
    Phone(400f, 900f),
    Tablet(700f, 1000f),
    Desktop(1300f, 900f),
    Short(780f, 360f)
}

/** Longer than the debounce of the app's clicks: a quicker second press is dropped on purpose. */
private const val PRESS_PAUSE_MILLIS = 320L

/**
 * Draws a screen in memory, without a window, in [languageTag] and lets [block] press its controls. A tall [height]
 * keeps every control of a scrolling screen in view. The glass is plain: a blur is drawn here by the processor and
 * takes most of the time of a test, and nobody looks at the picture.
 */
@OptIn(ExperimentalTestApi::class)
internal fun screenTest(
    window: TestWindow = TestWindow.Phone,
    height: Float = window.height,
    languageTag: String = "en",
    isDarkTheme: Boolean = true,
    fontScale: Float = 1f,
    windowCaption: WindowCaption = WindowCaption(),
    screen: @Composable () -> Unit,
    block: SkikoComposeUiTest.() -> Unit
) = runSkikoComposeUiTest(size = Size(window.width, height), density = Density(1f, fontScale)) {
    setContent {
        AppTheme(isDarkTheme = isDarkTheme, languageTag = languageTag, windowCaption = windowCaption) {
            CompositionLocalProvider(LocalGlassLook provides GlassLook(material = GlassMaterial.Plain)) {
                Box(modifier = Modifier.fillMaxSize().background(AppTheme.color.basic.background)) {
                    screen()
                }
            }
        }
    }

    block()
}

/** The [index]-th control named [name]: by its text or, for an icon, by its description. */
@OptIn(ExperimentalTestApi::class)
internal fun SkikoComposeUiTest.control(name: String, index: Int = 0): SemanticsNodeInteraction =
    onAllNodes(hasClickAction() and (hasText(name) or hasContentDescription(name)))[index]

@OptIn(ExperimentalTestApi::class)
internal fun SkikoComposeUiTest.press(name: String, index: Int = 0) {
    Thread.sleep(PRESS_PAUSE_MILLIS)
    control(name, index).performClick()
    waitForIdle()
}

/** [press] of a control below the edge of a scrolled column: a press outside the window reaches nobody. */
@OptIn(ExperimentalTestApi::class)
internal fun SkikoComposeUiTest.scrollAndPress(name: String) {
    control(name).performScrollTo()
    press(name)
}

/** Remembers what a screen asked its logic for. */
internal class RecordedEvents {
    private val events = mutableListOf<Any>()

    fun add(event: Any) {
        events += event
    }

    /** [expected] is exactly what came since the last check. */
    fun assertNext(vararg expected: Any) {
        assertEquals(expected.toList(), takeNext())
    }

    /** For the events whose values are not known to the last digit. */
    fun takeNext(): List<Any> = events.toList().also { events.clear() }
}