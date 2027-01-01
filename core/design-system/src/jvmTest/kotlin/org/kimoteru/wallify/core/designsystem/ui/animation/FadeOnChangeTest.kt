package org.kimoteru.wallify.core.designsystem.ui.animation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange

private const val OUTER = "outer"
private const val LONGER_THAN_A_FADE = 1_000L

class FadeOnChangeTest {

    private var columns by mutableIntStateOf(2)

    @Test
    fun contentThatAppearsIsNotFaded() = fadeTest {
        assertEquals(1f, brightness())
    }

    /** Never at full strength first: the jump of the shape would be seen. */
    @Test
    fun newShapeIsDimmedFromItsFirstFrameAndComesBack() = fadeTest {
        listOf(3, 2).forEach { changed ->
            columns = changed
            mainClock.advanceTimeByFrame()
            assertTrue(brightness() < 0.5f, "$changed columns: ${brightness()}")

            mainClock.advanceTimeBy(LONGER_THAN_A_FADE)
            assertEquals(1f, brightness())
        }
    }

    private fun fadeTest(block: ComposeUiTest.() -> Unit) = componentTest(
        content = {
            Box(modifier = Modifier.testTag(OUTER).size(10.dp).background(Color.Black)) {
                Box(modifier = Modifier.fadeOnChange(columns).size(10.dp).background(Color.White))
            }
        }
    ) {
        mainClock.autoAdvance = false
        block()
    }

    private fun ComposeUiTest.brightness(): Float =
        onNodeWithTag(OUTER).captureToImage().toPixelMap().let { pixels -> pixels[5, 5].red }
}