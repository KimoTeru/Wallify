package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons

@OptIn(ExperimentalTestApi::class)
class DockScrollTest {

    private lateinit var scroll: DockScroll
    private var selected by mutableIntStateOf(0)

    @Test
    fun dockGetsSmallerWithTheFingerAndGrowsBack() = scrollTest(contentHeight = 2_000.dp) {
        val whole = dockSize()

        drag(by = -DISTANCE / 2)
        assertEquals(0.5f, scroll.squeeze)
        val half = dockSize()

        drag(by = -DISTANCE)
        assertEquals(1f, scroll.squeeze)
        val small = dockSize()

        assertTrue(whole.width > half.width && half.width > small.width, "$whole $half $small")
        assertEquals(listOf(64.dp, 56.dp, 48.dp), listOf(whole.height, half.height, small.height))

        drag(by = DISTANCE)
        assertEquals(whole, dockSize())
    }

    @Test
    fun dockLetGoHalfwayMovesToTheNearerSize() = scrollTest(contentHeight = 2_000.dp) {
        drag(by = -DISTANCE / 4)
        letGo()
        assertEquals(0f, scroll.squeeze)

        drag(by = -DISTANCE * 3 / 4)
        letGo()
        assertEquals(1f, scroll.squeeze)
    }

    @Test
    fun dockStaysWholeOverContentThatFits() = scrollTest(contentHeight = 100.dp) {
        drag(by = -DISTANCE)

        assertEquals(0f, scroll.squeeze)
    }

    @Test
    fun tabOfTheSmallDockIsPressed() = scrollTest(contentHeight = 2_000.dp) {
        drag(by = -DISTANCE)
        letGo(isHeldAgain = false)

        onNodeWithContentDescription(Tabs.last()).performClick()
        waitForIdle()

        assertEquals(Tabs.lastIndex, selected)
    }

    private fun ComposeUiTest.dockSize(): DpSize = onNodeWithTag(DOCK).getUnclippedBoundsInRoot().size

    private fun scrollTest(contentHeight: Dp, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            AppTheme {
                scroll = rememberDockScroll()
                Box(modifier = Modifier.size(width = 400.dp, height = 300.dp)) {
                    Box(
                        modifier = Modifier
                            .testTag(LIST)
                            .size(300.dp)
                            .nestedScroll(scroll)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(contentHeight))
                    }

                    GlassDock(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .testTag(DOCK),
                        items = Tabs.map { name -> GlassNavItem(icon = AppIcons.Download, label = name) },
                        selectedIndex = selected,
                        squeeze = scroll::squeeze,
                        onSelect = { index -> selected = index }
                    )
                }
            }
        }

        // Past the slop: from here on every move of the finger is a move of the list.
        onNodeWithTag(LIST).performTouchInput {
            down(Offset(150f, 250f))
            moveBy(Offset(0f, -viewConfiguration.touchSlop))
        }
        block()
    }

    private fun ComposeUiTest.drag(by: Float) {
        onNodeWithTag(LIST).performTouchInput { moveBy(Offset(0f, by)) }
        waitForIdle()
    }

    /** The finger rests before it leaves, so the list does not fly on; then it takes hold of the list again. */
    private fun ComposeUiTest.letGo(isHeldAgain: Boolean = true) {
        onNodeWithTag(LIST).performTouchInput {
            advanceEventTime(500L)
            up()
        }
        waitForIdle()
        if (!isHeldAgain) return

        onNodeWithTag(LIST).performTouchInput {
            down(Offset(150f, 250f))
            moveBy(Offset(0f, -viewConfiguration.touchSlop))
        }
        waitForIdle()
    }

    private companion object {
        const val LIST = "list"
        const val DOCK = "dock"

        /** The height of the whole dock: the density of the test is 1. */
        const val DISTANCE = 64f
        val Tabs = listOf("Feed", "Topics", "Collections", "Random", "Studio", "Settings")
    }
}