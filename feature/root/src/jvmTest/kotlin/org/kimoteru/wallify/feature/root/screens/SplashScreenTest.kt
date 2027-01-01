package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi

@OptIn(ExperimentalTestApi::class)
class SplashScreenTest {

    private val events = RecordedEvents()

    @Test
    fun wholeMarkIsSeenFirst() = splashTest {
        val picture = picture()

        assertTrue(picture.hasFirstStroke() && picture.hasLastStroke())
    }

    @Test
    fun markIsErasedFromItsEnd() = splashTest {
        mainClock.advanceTimeBy(LAST_STROKE_ERASED)
        val picture = picture()

        assertTrue(picture.hasFirstStroke())
        assertFalse(picture.hasLastStroke())
    }

    @Test
    fun appGoesOnOnlyWhenTheMarkIsErased() = splashTest {
        mainClock.advanceTimeBy(ALMOST_ERASED)
        events.assertNext()

        mainClock.advanceTimeBy(MOMENT)
        events.assertNext(UiEvent.EndAnimation)
        assertFalse(picture().hasFirstStroke())
    }

    /** The test opens a screen and waits for its end; here the splash comes after that, and every moment is seen. */
    private fun splashTest(block: SkikoComposeUiTest.() -> Unit) {
        var isOpen by mutableStateOf(false)

        screenTest(screen = { if (isOpen) SplashUi(component = Splash()) }) {
            mainClock.autoAdvance = false
            isOpen = true
            mainClock.advanceTimeByFrame()

            block()
        }
    }

    private fun SkikoComposeUiTest.picture(): PixelMap = onRoot().captureToImage().toPixelMap()

    private fun PixelMap.hasFirstStroke(): Boolean = isDrawnAt(-STROKE_FROM_CENTER)

    private fun PixelMap.hasLastStroke(): Boolean = isDrawnAt(STROKE_FROM_CENTER)

    /** The top of the letter, against the color of the corner. */
    private fun PixelMap.isDrawnAt(fromCenter: Int): Boolean =
        this[width / 2 + fromCenter, height / 2 - STROKE_TOP] != this[0, 0]

    private inner class Splash : SplashComponent {
        @Composable
        override fun getUiState(): UiState = UiState()

        override fun obtainUiEvent(event: UiEvent) = events.add(event)
    }

    private companion object {
        const val LAST_STROKE_ERASED = 550L
        const val ALMOST_ERASED = 800L
        const val MOMENT = 200L

        const val STROKE_FROM_CENTER = 57
        const val STROKE_TOP = 34
    }
}