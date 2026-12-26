package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import kotlin.test.Test
import org.kimoteru.wallify.core.presentation.ui.CONTENT_WAIT_MILLIS
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashCover
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi

@OptIn(ExperimentalTestApi::class)
class SplashScreenTest {

    private val events = RecordedEvents()
    private var isContentShown by mutableStateOf(false)

    @Test
    fun appGoesOnOnlyWhenTheLetterIsWritten() = splashTest(splash = { SplashUi(component = Splash()) }) {
        mainClock.advanceTimeBy(ALMOST_WRITTEN)
        events.assertNext()

        mainClock.advanceTimeBy(MOMENT)
        events.assertNext(UiEvent.EndAnimation)
    }

    @Test
    fun splashStaysUntilTheFirstScreenHasItsContent() = splashTest(
        splash = { SplashCover(isContentShown = isContentShown) }
    ) {
        mainClock.advanceTimeBy(CONTENT_WAIT_MILLIS - MOMENT)
        onAllNodesWithText(NAME).assertCountEquals(1)

        isContentShown = true
        mainClock.advanceTimeBy(MOMENT)
        onAllNodesWithText(NAME).assertCountEquals(0)
    }

    @Test
    fun hungRequestDoesNotLockTheUserOut() = screenTest(
        screen = { SplashCover(isContentShown = false, waitMillis = SHORT_WAIT) }
    ) {
        waitUntil(timeoutMillis = LONG_WAIT) { onAllNodesWithText(NAME).fetchSemanticsNodes().isEmpty() }
    }

    /** The test opens a screen and waits for its end; here the splash comes after that, and every moment is seen. */
    private fun splashTest(splash: @Composable () -> Unit, block: SkikoComposeUiTest.() -> Unit) {
        var isOpen by mutableStateOf(false)

        screenTest(screen = { if (isOpen) splash() }) {
            mainClock.autoAdvance = false
            isOpen = true
            mainClock.advanceTimeByFrame()

            block()
        }
    }

    private inner class Splash : SplashComponent {
        @Composable
        override fun getUiState(): UiState = UiState()

        override fun obtainUiEvent(event: UiEvent) = events.add(event)
    }

    private companion object {
        const val NAME = "Wallify"
        const val ALMOST_WRITTEN = 700L
        const val MOMENT = 600L
        const val SHORT_WAIT = 100L
        const val LONG_WAIT = 10_000L
    }
}