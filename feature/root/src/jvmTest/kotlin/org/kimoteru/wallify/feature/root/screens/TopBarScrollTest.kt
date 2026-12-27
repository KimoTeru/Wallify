package org.kimoteru.wallify.feature.root.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TopBarScrollTest {

    /** The list is far from its top when the title comes back. */
    @Test
    fun titleGoesAwayOnTheWayDownAndComesBackOnTheWayUp() = screenTest(
        screen = { SampleScreens.Random(cards = List(40) { index -> card("p$index", "Lee") }) }
    ) {
        onNodeWithText("Random").assertIsDisplayed()

        repeat(3) { drag(from = 800f, to = 200f) }
        onNodeWithText("Random").assertIsNotDisplayed()

        drag(from = 300f, to = 500f)
        onNodeWithText("Random").assertIsDisplayed()
    }

    private fun SkikoComposeUiTest.drag(from: Float, to: Float) {
        onRoot().performTouchInput { swipe(start = Offset(200f, from), end = Offset(200f, to)) }
        waitForIdle()
    }
}