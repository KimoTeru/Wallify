package org.kimoteru.wallify.core.designsystem.ui.text

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.ui.badge.DefaultBadge
import org.kimoteru.wallify.core.designsystem.ui.chart.Sparkline
import org.kimoteru.wallify.core.designsystem.ui.divider.DashedHorizontalDivider
import org.kimoteru.wallify.core.designsystem.ui.divider.DefaultHorizontalDivider
import org.kimoteru.wallify.core.designsystem.ui.divider.DefaultVerticalDivider
import org.kimoteru.wallify.core.designsystem.ui.edit_text.DefaultTextField
import org.kimoteru.wallify.core.designsystem.ui.indicator.DefaultPageIndicator
import org.kimoteru.wallify.core.designsystem.ui.indicator.DefaultProgressIndicator
import org.kimoteru.wallify.core.designsystem.ui.info.InfoLine
import org.kimoteru.wallify.core.designsystem.ui.layout.ImageTitleLayout
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar

@OptIn(ExperimentalTestApi::class)
class TextComponentsTest {

    private val events = mutableListOf<String>()

    @Test
    fun fieldShowsItsHintUntilItHasATextAndKeepsTheLimit() {
        var value by mutableStateOf(TextFieldValue())

        componentTest(
            content = {
                DefaultTextField(
                    value = value,
                    onValueChange = { value = it },
                    hint = "Name",
                    maxLength = 4,
                    maxLines = 1,
                    leadingIcon = { Text("@") },
                    icons = { Text("x") },
                    filterInput = { input -> input.copy(text = input.text.lowercase()) }
                )
            }
        ) {
            onNodeWithText("Name").assertIsDisplayed()

            onNode(hasSetTextAction()).performTextInput("JANE EXAMPLE")
            waitForIdle()
            assertEquals("jane", value.text)
            onAllNodesWithText("Name").assertCountEquals(0)

            onNode(hasSetTextAction()).performTextReplacement("Kim")
            waitForIdle()
            assertEquals("kim", value.text)
        }
    }

    /** The screen may put another text in, for example clear the field. */
    @Test
    fun fieldFollowsItsValue() {
        var value by mutableStateOf(TextFieldValue("lake"))

        componentTest(content = { DefaultTextField(value = value, onValueChange = { value = it }, hint = "Search") }) {
            onNodeWithText("lake").assertIsDisplayed()

            value = TextFieldValue()
            waitForIdle()

            onNodeWithText("Search").assertIsDisplayed()
        }
    }

    @Test
    fun textsHaveTheirMarks() = componentTest(
        content = {
            Column {
                TextIcon(
                    title = "Title",
                    isTextWeighted = true,
                    leftRow = { Text("left") },
                    rightRow = { Text("right") }
                )
                TextBullet(text = "Point")
                TextStar()
                InfoLine(title = "Camera", subtitle = "X100")
                DefaultBadge(modifier = Modifier.size(24.dp), count = 7)
            }
        }
    ) {
        listOf("left", "Title", "right", "•", "Point", "*", "Camera", "X100", "7").forEach { text ->
            onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test
    fun barHasOnlyTheActionsItIsGiven() = componentTest(
        content = {
            Column {
                DefaultTopBar(
                    title = "Photo",
                    onBack = { events += "back" },
                    onClose = { events += "close" },
                    actions = { Text("More") }
                )
                DefaultTopBar(actionsLeft = { Text("Left") }, actionsRight = { Text("Right") })
            }
        }
    ) {
        press("Back")
        press("Close")

        assertEquals(listOf("back", "close"), events)
        listOf("Photo", "More", "Left", "Right").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun pictureWithATitleOffersItsAction() = componentTest(
        content = {
            Column {
                ImageTitleLayout(
                    modifier = Modifier.height(300.dp),
                    imageRes = 0,
                    title = "Nothing here",
                    subtitle = "Add a photo",
                    primaryButtonText = "Add",
                    onPrimaryClick = { events += "add" }
                )
                ImageTitleLayout(imageRes = 0, title = "Centered", subtitle = "Text", isContentCenter = true)
            }
        }
    ) {
        press("Add")

        assertEquals(listOf("add"), events)
        listOf("Nothing here", "Add a photo", "Centered").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    /** These are only drawn, so their pixels are looked at. */
    @Test
    fun linesAndSignsAreDrawn() = componentTest(
        content = {
            Column {
                DefaultHorizontalDivider(modifier = Modifier.size(100.dp, 4.dp).testTag("line"), thickness = 4.dp)
                Row(modifier = Modifier.height(40.dp)) {
                    DefaultVerticalDivider(modifier = Modifier.testTag("side"), thickness = 4.dp)
                }
                DashedHorizontalDivider(modifier = Modifier.testTag("dashes"), thickness = 4.dp)
                DefaultPageIndicator(modifier = Modifier.testTag("pages"), pageCount = 3, currentPage = 1)
                Sparkline(modifier = Modifier.size(100.dp, 40.dp).testTag("chart"), values = listOf(1, 5, 2))
                DefaultProgressIndicator(modifier = Modifier.size(24.dp).testTag("done"), isCompleted = true)
            }
        }
    ) {
        mainClock.advanceTimeBy(1_000)

        listOf("line", "side", "dashes", "pages", "chart", "done").forEach { assertTrue(isDrawn(it), it) }
    }

    @Test
    fun chartOfOneValueIsEmpty() = componentTest(
        content = { Sparkline(modifier = Modifier.size(100.dp, 40.dp).testTag("chart"), values = listOf(1)) }
    ) {
        assertTrue(!isDrawn("chart"))
    }

    private fun ComposeUiTest.isDrawn(tag: String): Boolean {
        val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()

        return (0 until pixels.width).any { x -> (0 until pixels.height).any { y -> pixels[x, y].alpha > 0f } }
    }
}