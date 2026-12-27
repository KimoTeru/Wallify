package org.kimoteru.wallify.feature.root.screens

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.GraphicsMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

/** A screen looks the same whatever was before it: the way to it, a transition cut short, a setting just chosen. */
@OptIn(ExperimentalTestApi::class)
class AppTransitionTest : AppTest() {

    @Test
    fun tabAfterTheLightSettingsLooksAsAlways() = tabsAfterTheSettingsLookAsAlways(GraphicsMode.Light)

    @Test
    fun tabAfterTheBalancedSettingsLooksAsAlways() = tabsAfterTheSettingsLookAsAlways(GraphicsMode.Balanced)

    /** Every tab is opened from every other one. */
    @Test
    fun tabLooksTheSameWhereverItIsOpenedFrom() = appTest {
        waitForControl(FEED_PHOTO)
        val usual = usualPictures(Tabs)

        Tabs.forEach { from ->
            (Tabs - from).forEach { tab ->
                tapInTheDock(from)
                tapInTheDock(tab)

                waitForPicture(usual.getValue(tab), "$tab after $from")
            }
        }
    }

    /** A user in a hurry does not wait for a transition to end. */
    @Test
    fun tabChosenInTheMiddleOfATransitionIsTheOneThatStays() = appTest {
        waitForControl(FEED_PHOTO)
        val usual = usualPictures(Tabs)

        Tabs.forEach { last ->
            mainClock.autoAdvance = false
            (Tabs - last).take(3).plus(last).forEach { tab ->
                forgetLastPress()
                control(tab).performClick()
                queue.scheduler.runCurrent()
                mainClock.advanceTimeBy(HALF_A_TRANSITION_MILLIS)
            }
            mainClock.autoAdvance = true

            waitForPicture(usual.getValue(last), "$last after a hurry")
        }
    }

    /** The photo over the profile is the first of the photos, and the list of the collections does not load them. */
    @Test
    fun profileLeftOnItsCollectionsKeepsItsPhoto() = appTest {
        waitForControl(FEED_PHOTO)
        tap("Studio")
        waitForControl("Portrait")
        tap("Collections")
        waitForControl("Sea")
        // Without the dock: the mouse is over another button of it now.
        val header = { picture().copyOf(HEADER_PIXELS) }
        val left = header()

        tapInTheDock("Random")
        tapInTheDock("Studio")

        waitUntil("the profile has its photo", TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            left.contentEquals(header())
        }
    }

    /**
     * Presses whatever is on screen, in an order nobody would think of. The app must stay alive, always have something
     * to press and find its way back to the feed or to the sign-in. A failed walk is repeated by its number.
     */
    @Test
    fun anyOrderOfPressesLeadsBackHome() = RandomWalks.forEach { seed ->
        stopKoinAfterTest()
        startKoinWithFakes()
        authRepository.session.tryEmit(true)

        appTest {
            waitForControl(FEED_PHOTO)
            val steps = mutableListOf<String>()

            runCatching {
                walk(Random(seed), steps)
                comeBackHome()
            }.onFailure { failure ->
                val last = steps.takeLast(LAST_STEPS).joinToString("\n")
                throw AssertionError("Walk $seed failed with $failure after\n$last", failure)
            }
        }
    }

    private fun SkikoComposeUiTest.walk(random: Random, steps: MutableList<String>) = repeat(STEPS_OF_A_WALK) {
        val controls = onAllNodes(hasClickAction() and isEnabled()).fetchSemanticsNodes()
        assertTrue(controls.isNotEmpty(), "nothing to press")

        if (random.nextInt(BACK_ONCE_IN) == 0) {
            steps += "back"
            goBack()
        } else {
            val control = controls.random(random).config
            steps += control.nameOfControl()
            forgetLastPress()
            // At once: `runOnIdle` would wait again, and the control may leave the screen meanwhile.
            runOnUiThread { control[SemanticsActions.OnClick].action?.invoke() }
            settle()
        }
    }

    private fun SkikoComposeUiTest.comeBackHome() {
        var backs = 0
        while (goBack()) assertTrue(backs++ < STEPS_OF_A_WALK, "back never ends")

        assertTrue(
            listOf("All photos", "Sign in with Unsplash").any { home ->
                onAllNodes(hasText(home) or hasContentDescription(home)).fetchSemanticsNodes().isNotEmpty()
            },
            "neither the feed nor the sign-in"
        )
    }

    /** Nothing of the settings is left on the next tab, whatever was chosen in them a moment ago. */
    private fun tabsAfterTheSettingsLookAsAlways(graphics: GraphicsMode) {
        settingsRepository.settings.value = UserSettings(graphicsMode = graphics)

        appTest {
            waitForControl(FEED_PHOTO)
            val tabs = listOf("Collections", "Random", "Studio", "Curated")
            val usual = usualPictures(tabs)

            AnimationSpeed.entries.forEach { speed ->
                tabs.forEach { tab ->
                    tap("Settings")
                    settingsRepository.settings.value = UserSettings(graphicsMode = graphics, animationSpeed = speed)
                    settle()

                    tap(tab)

                    waitForPicture(usual.getValue(tab), "$tab after $speed")
                }
            }
        }
    }

    /** The first visit loads the photos, and the picture is taken on the second one. */
    private fun SkikoComposeUiTest.usualPictures(tabs: List<String>): Map<String, IntArray> {
        tabs.forEach { tab -> tap(tab) }

        return tabs.associateWith { tab ->
            tap(tab)
            picture()
        }
    }

    /** The photos come in a moment later; what is left of another screen would stay. */
    private fun SkikoComposeUiTest.waitForPicture(usual: IntArray, name: String) =
        waitUntil("$name looks as usual", TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            usual.contentEquals(picture())
        }

    private fun SkikoComposeUiTest.picture(): IntArray = onRoot().captureToImage().toPixelMap().buffer

    /** The dock lies over the screens, which may have a control of the same name. */
    private fun SkikoComposeUiTest.tapInTheDock(tab: String) {
        forgetLastPress()
        onAllNodes(hasClickAction() and (hasText(tab) or hasContentDescription(tab))).onLast().performClick()
        settle()
    }

    private fun SemanticsConfiguration.nameOfControl(): String =
        (getOrNull(SemanticsProperties.ContentDescription) ?: getOrNull(SemanticsProperties.Text)).toString()

    private companion object {
        val Tabs = listOf("All photos", "Curated", "Collections", "Random", "Studio", "Settings")
        const val HALF_A_TRANSITION_MILLIS = 250L

        /** The upper 300 lines of a phone. */
        const val HEADER_PIXELS = 400 * 300

        /** Always the same walks: a test that fails only sometimes teaches nobody. */
        val RandomWalks = 1..3
        const val STEPS_OF_A_WALK = 60
        const val BACK_ONCE_IN = 8
        const val LAST_STEPS = 12
    }
}