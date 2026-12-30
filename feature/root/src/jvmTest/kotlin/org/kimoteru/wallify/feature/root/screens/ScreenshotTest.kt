package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

private const val FOLDER = "src/jvmTest/screenshots"

/** Enough to fill the highest window, each in a color of its own: a card out of its place is seen. */
private const val CARDS = 24
private const val COLOR_STEP = 0x0A1420L
private const val FIRST_COLOR = 0xFF203040L

/** A letter smoothed another way is not a change; a moved button is far more than this share of the pixels. */
private const val ALLOWED_CHANGE = 0.002f

/**
 * The look of every screen against the picture that was accepted: an accidental change of a color, a margin or a font
 * is seen here at once. On a phone in both schemes, on a tablet and in a window of a computer; loading, empty and error
 * are in [StateScreenshotTest]. A change on purpose is recorded anew (`code/testing.md` § Pictures of the screens).
 */
class ScreenshotTest {

    private val photos = List(CARDS) { index ->
        card("p$index", "Jane Example").copy(colorArgb = FIRST_COLOR + index * COLOR_STEP)
    }
    private val collections = List(CARDS) { index -> collectionCard("c$index", "Collection $index") }

    @Test
    fun splash() = look("splash") { SampleScreens.Splash() }

    @Test
    fun signIn() = look("sign-in") { SampleScreens.Auth() }

    @Test
    fun feed() = look("feed") { SampleScreens.Feed(cards = photos) }

    @Test
    fun filters() = look("filters") { SampleScreens.Feed(isFiltersVisible = true, cards = photos) }

    @Test
    fun topics() = look("topics") { SampleScreens.Topics(cards = photos) }

    @Test
    fun random() = look("random") { SampleScreens.Random(cards = photos) }

    @Test
    fun photo() = look("photo") { SampleScreens.Photo() }

    @Test
    fun collections() = look("collections") { SampleScreens.Collections(cards = collections) }

    @Test
    fun collection() = look("collection") { SampleScreens.Collection(cards = photos) }

    @Test
    fun profile() = look("profile") { SampleScreens.Profile(cards = photos) }

    @Test
    fun downloads() = look("downloads") { SampleScreens.Downloads() }

    @Test
    fun settings() = look("settings") { SampleScreens.Settings() }

    private fun look(name: String, screen: @Composable () -> Unit) {
        capture("$name-phone-night", screen = screen)
        capture("$name-phone-day", isDarkTheme = false, screen = screen)
        capture("$name-tablet-night", window = TestWindow.Tablet, screen = screen)
        capture("$name-desktop-night", window = TestWindow.Desktop, screen = screen)
    }
}

/** Draws [screen] and compares it with the accepted picture [name]; on a phone at night unless told otherwise. */
@OptIn(ExperimentalTestApi::class)
internal fun capture(
    name: String,
    window: TestWindow = TestWindow.Phone,
    isDarkTheme: Boolean = true,
    screen: @Composable () -> Unit
) = screenTest(window = window, isDarkTheme = isDarkTheme, screen = screen) {
    waitForIdle()

    onRoot().captureRoboImage(
        filePath = "$FOLDER/$name.png",
        roborazziOptions = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = ALLOWED_CHANGE)
        )
    )
}