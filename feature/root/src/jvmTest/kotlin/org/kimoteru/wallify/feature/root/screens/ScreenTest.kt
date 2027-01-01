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
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

/**
 * Window sizes the screens are tested in, in dp: a phone, the smallest one and a tablet, each upright and on its side
 * ([Short] is the phone), a computer and a large monitor. The tablet on its side is expanded and still too narrow for
 * two columns of text.
 */
internal enum class TestWindow(val width: Float, val height: Float) {
    Phone(400f, 900f),
    Short(780f, 360f),
    SmallPhone(320f, 640f),
    SmallPhoneLandscape(640f, 320f),
    Tablet(700f, 1000f),
    TabletLandscape(1000f, 700f),
    Desktop(1300f, 900f),
    Monitor(1920f, 1080f);

    val isLandscape: Boolean get() = width > height
}

/**
 * Draws a screen in memory, without a window, in [languageTag] and lets [block] press its controls. A tall [height]
 * keeps every control of a scrolling screen in view. The [glass] is plain unless the test is about it: a blur is drawn
 * here by the processor and takes most of the time of a test, and nobody looks at the picture.
 */
@OptIn(ExperimentalTestApi::class)
internal fun screenTest(
    window: TestWindow = TestWindow.Phone,
    height: Float = window.height,
    languageTag: String = "en",
    isDarkTheme: Boolean = true,
    fontScale: Float = 1f,
    glass: GlassMaterial = GlassMaterial.Plain,
    windowCaption: WindowCaption = WindowCaption(),
    screen: @Composable () -> Unit,
    block: SkikoComposeUiTest.() -> Unit
) = runSkikoComposeUiTest(size = Size(window.width, height), density = Density(1f, fontScale)) {
    setContent {
        AppTheme(isDarkTheme = isDarkTheme, languageTag = languageTag, windowCaption = windowCaption) {
            CompositionLocalProvider(LocalGlassLook provides GlassLook(material = glass)) {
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
    forgetLastPress()
    control(name, index).performClick()
    waitForIdle()
}

/** [press] of a control below the edge of a scrolled column: a press outside the window reaches nobody. */
@OptIn(ExperimentalTestApi::class)
internal fun SkikoComposeUiTest.scrollAndPress(name: String) {
    control(name).performScrollTo()
    press(name)
}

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