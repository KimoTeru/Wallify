package org.kimoteru.wallify.core.designsystem.ui.animation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.AlphaAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingAnimatedContent
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingAnimation
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingHorizontalAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingVerticalDownAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingVerticalTopAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateDp
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateFloat
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateInt
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateOffset
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateScaleVisible
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateSize
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedBackground
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedBorder
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedCollapsibleHeight
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedHeight
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedOffset
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedPadding
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedScale
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedSize
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedWidth

/** Where an animation ends: the way there is a matter of taste, a wrong end is a bug. */
@OptIn(ExperimentalTestApi::class)
class ComposeAnimationsTest {

    private var isVisible by mutableStateOf(true)

    @Test
    fun valuesGoToTheirTargetAndHide() {
        var values: List<Any> = emptyList()

        componentTest(
            content = {
                values = listOf(
                    animateColor(Color.Red, defaultValue = Color.Blue, visible = isVisible),
                    animateColor(Color.Red, visible = isVisible),
                    animateDp(10.dp, visible = isVisible),
                    animateFloat(if (isVisible) 1f else 0f),
                    animateInt(if (isVisible) 5 else 0),
                    animateOffset(x = if (isVisible) 4.dp else 0.dp),
                    animateSize(if (isVisible) Size(4f, 4f) else Size.Zero),
                    animateScaleVisible(isVisible),
                    animateAlpha(targetValue = 0.5f, visible = isVisible)
                )
            }
        ) {
            waitForIdle()
            val offset = with(density) { Offset(4.dp.toPx(), 0f) }
            assertEquals(listOf(Color.Red, Color.Red, 10.dp, 1f, 5, offset, Size(4f, 4f), 1f, 0.5f), values)

            isVisible = false
            waitForIdle()
            assertEquals(
                listOf(Color.Blue, Color.Transparent, Dp.Hairline, 0f, 0, Offset.Zero, Size.Zero, 0f, 0f),
                values
            )
        }
    }

    @Test
    fun blocksTakeTheirPlaceAndGiveItBack() = componentTest(
        content = {
            Column {
                Block("height", Modifier.animatedHeight(isVisible))
                Block("width", Modifier.animatedWidth(isVisible))
                Block("size", Modifier.animatedSize(isVisible))
                Block("scale", Modifier.animatedScale(isVisible))
                Block("collapsible", Modifier.animatedCollapsibleHeight(isVisible))
            }
        }
    ) {
        waitForIdle()
        listOf("height", "width", "size", "scale", "collapsible").forEach { tag ->
            assertEquals(BLOCK to BLOCK, size(tag).run { width to height }, tag)
        }

        isVisible = false
        waitForIdle()
        listOf("height", "size", "scale", "collapsible").forEach { assertEquals(0.dp, size(it).height, it) }
        listOf("width", "size", "scale").forEach { assertEquals(0.dp, size(it).width, it) }

        isVisible = true
        waitForIdle()
        listOf("height", "width", "size", "collapsible").forEach { assertEquals(BLOCK, size(it).height, it) }
    }

    /** A block that is hidden from the start knows its height when it is opened. */
    @Test
    fun hiddenBlockOpensToItsHeight() {
        isVisible = false

        componentTest(content = { Block("block", Modifier.animatedCollapsibleHeight(isVisible)) }) {
            waitForIdle()
            assertEquals(0.dp, size("block").height)

            isVisible = true
            waitForIdle()
            assertEquals(BLOCK, size("block").height)
        }
    }

    @Test
    fun blockMovesAndGetsItsMargins() = componentTest(
        content = {
            Column {
                Box(modifier = Modifier.testTag("sides").animatedPadding(10.dp, 5.dp, isVisible)) { Block() }
                Box(modifier = Modifier.testTag("values").animatedPadding(PaddingValues(6.dp), isVisible)) { Block() }
                Box(modifier = Modifier.animatedOffset(x = if (isVisible) 8.dp else 0.dp)) { Block("moved") }
            }
        }
    ) {
        waitForIdle()
        assertEquals(BLOCK + 20.dp to BLOCK + 10.dp, size("sides").run { width to height })
        assertEquals(BLOCK + 12.dp, size("values").width)
        assertEquals(8.dp, onNodeWithTag("moved").getUnclippedBoundsInRoot().left)

        isVisible = false
        waitForIdle()
        assertEquals(BLOCK, size("sides").width)
        assertEquals(BLOCK, size("values").width)
        assertEquals(0.dp, onNodeWithTag("moved").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun colorsAppearAndDisappear() = componentTest(
        content = {
            Column {
                Box(modifier = Modifier.testTag("background").size(BLOCK).animatedBackground(Color.Red, isVisible))
                Box(
                    modifier = Modifier
                        .testTag("border")
                        .size(BLOCK)
                        .animatedBorder(4.dp, Color.Red, visible = isVisible)
                )
                Block("alpha", Modifier.animatedAlpha(alpha = 1f, visible = isVisible))
                Block("full", Modifier.animatedAlpha(visible = isVisible))
            }
        }
    ) {
        val tags = listOf("background", "border", "alpha", "full")
        waitForIdle()
        tags.forEach { assertEquals(Color.Red, corner(it), it) }

        isVisible = false
        waitForIdle()
        tags.forEach { assertTrue(corner(it) != Color.Red, it) }
    }

    @Test
    fun hiddenContentLeavesTheScreen() = componentTest(
        content = {
            Column {
                AlphaAnimated(visible = isVisible) { Text(CONTENT) }
                HidingAnimation(visible = isVisible) { Text(CONTENT) }
                HidingHorizontalAnimated(visible = isVisible) { Text(CONTENT) }
                HidingVerticalDownAnimated(visible = isVisible) { Text(CONTENT) }
                HidingVerticalTopAnimated(visible = isVisible) { Text(CONTENT) }
                HidingAnimatedContent(targetState = isVisible) { isShown -> Text(if (isShown) CONTENT else "Other") }
            }
        }
    ) {
        waitForIdle()
        onAllNodesWithText(CONTENT).assertCountEquals(6)

        isVisible = false
        waitForIdle()
        onAllNodesWithText(CONTENT).assertCountEquals(0)
        onAllNodesWithText("Other").assertCountEquals(1)

        isVisible = true
        waitForIdle()
        onAllNodesWithText(CONTENT).assertCountEquals(6)
    }

    @Composable
    private fun Block(tag: String = "", modifier: Modifier = Modifier) {
        Box(modifier = Modifier.testTag(tag).then(modifier)) {
            Box(modifier = Modifier.size(BLOCK).background(Color.Red))
        }
    }

    /** A block of no size has no bounds, so its size is asked of the node. */
    private fun ComposeUiTest.size(tag: String): DpSize =
        with(density) { onNodeWithTag(tag).fetchSemanticsNode().size.toSize().toDpSize() }

    private fun ComposeUiTest.corner(tag: String): Color = onNodeWithTag(tag).captureToImage().toPixelMap()[1, 1]

    private companion object {
        val BLOCK = 40.dp
        const val CONTENT = "Content"
    }
}