package org.kimoteru.wallify.core.designsystem.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.control
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.ui.card.DefaultColumnCard
import org.kimoteru.wallify.core.designsystem.ui.card.DefaultRowCard
import org.kimoteru.wallify.core.designsystem.ui.checkbox.CircleCheckbox
import org.kimoteru.wallify.core.designsystem.ui.selection.DefaultSelector
import org.kimoteru.wallify.core.designsystem.ui.selection.LabeledOption
import org.kimoteru.wallify.core.designsystem.ui.tab_row.DefaultTabRow
import org.kimoteru.wallify.core.designsystem.ui.tab_row.TextTabRow
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

/** Everything that is pressed: the press comes with the right value and only when the control is enabled. */
@OptIn(ExperimentalTestApi::class)
class ButtonsTest {

    private val pressed = mutableListOf<String>()

    @Test
    fun everyButtonAnswersAPress() = componentTest(
        content = {
            Column {
                DefaultTextButton(text = "Text") { pressed += "text" }
                DefaultTextIconButton(text = "Icon", icon = { Text("*") }) { pressed += "icon" }
                DefaultTextIconButton(text = "Bare") { pressed += "bare" }
                DefaultOutlineButton(text = "Outline") { pressed += "outline" }
                DefaultOutlineButton(
                    text = "Sides",
                    leftIcon = { Text("<") },
                    rightIcon = { Text(">") },
                    onClick = { pressed += "sides" }
                )
            }
        }
    ) {
        listOf("Text", "Icon", "Bare", "Outline", "Sides").forEach(::press)

        assertEquals(listOf("text", "icon", "bare", "outline", "sides"), pressed)
        onNodeWithText("<", substring = true).assertIsDisplayed()
    }

    @Test
    fun disabledButtonStaysSilent() = componentTest(
        content = { DefaultTextButton(text = "Save", enabled = false) { pressed += "save" } }
    ) {
        control("Save").assertIsNotEnabled()
        press("Save")

        assertEquals(emptyList(), pressed)
    }

    @Test
    fun cardIsPressedOnlyWhenItLeadsSomewhere() = componentTest(
        content = {
            Column {
                DefaultColumnCard(elevation = 4.dp, onClick = { pressed += "column" }) { Text("Column") }
                DefaultRowCard(elevation = 4.dp, corners = 8.dp, onClick = { pressed += "row" }) { Text("Row") }
                DefaultColumnCard(shape = CircleShape) { Text("Plain column") }
                DefaultRowCard { Text("Plain row") }
            }
        }
    ) {
        press("Column")
        press("Row")
        onNodeWithText("Plain column").performClick()
        onNodeWithText("Plain row").performClick()

        assertEquals(listOf("column", "row"), pressed)
    }

    @Test
    fun selectorGivesTheChosenOption() {
        var selected by mutableStateOf<Option?>(null)

        componentTest(
            content = {
                DefaultSelector(
                    items = Option.entries,
                    selectedItem = selected,
                    isEnableCornerErrorLine = selected == null,
                    onItemClick = { selected = it }
                )
            }
        ) {
            press("Large")

            assertEquals(Option.Large, selected)
        }
    }

    @Test
    fun checkboxTurnsOver() {
        var isChecked by mutableStateOf(false)

        componentTest(
            content = {
                Column {
                    CircleCheckbox(
                        modifier = Modifier.testTag("box"),
                        checked = isChecked,
                        onCheckedChange = { isChecked = it }
                    )
                    CircleCheckbox(checked = true, onCheckedChange = null, enabled = false)
                }
            }
        ) {
            forgetLastPress()
            onNodeWithTag("box").performClick()
            waitForIdle()
            assertEquals(true, isChecked)
        }
    }

    @Test
    fun tabsTellTheirIndex() {
        var selected by mutableIntStateOf(0)

        componentTest(
            content = {
                Column {
                    DefaultTabRow(tabs = listOf("Photos", "Likes"), selectedTabIndex = selected) { selected = it }
                    TextTabRow(tabs = listOf("New", "Popular", "Old"), selectedTabIndex = selected) { selected = it }
                }
            }
        ) {
            press("Likes")
            assertEquals(1, selected)
            control("Likes").assertIsSelected()

            press("New")
            assertEquals(0, selected)
        }
    }

    private enum class Option(override val label: String) : LabeledOption { Small("Small"), Large("Large") }
}