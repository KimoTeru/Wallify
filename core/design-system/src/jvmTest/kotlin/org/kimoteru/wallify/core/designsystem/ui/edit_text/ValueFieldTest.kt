package org.kimoteru.wallify.core.designsystem.ui.edit_text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSearchField
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField

@OptIn(ExperimentalTestApi::class)
class ValueFieldTest {

    private val reports = mutableListOf<String>()

    @Test
    fun everyChangeIsReportedOnce() {
        var value by mutableStateOf("Lake")

        componentTest(content = { Field(value) { value = it.also(reports::add) } }) {
            waitForIdle()
            assertEquals(emptyList(), reports)

            type(" one")
            type("s")

            assertEquals(listOf("Lake one", "Lake ones"), reports)
        }
    }

    @Test
    fun valueFromOutsideReplacesTheTextWithoutAReport() {
        var value by mutableStateOf("Lake")

        componentTest(content = { Field(value) { value = it.also(reports::add) } }) {
            value = "Sea"
            waitForIdle()

            assertEquals("Sea", typedText())
            assertEquals(emptyList(), reports)
            type("s")
            assertEquals("Seas", typedText())
        }
    }

    @Test
    fun lateEchoKeepsTheNewerText() {
        var value by mutableStateOf("")

        componentTest(content = { Field(value) { reports.add(it) } }) {
            type("a")
            type("b")

            value = "a"
            waitForIdle()

            assertEquals("ab", typedText())
            assertEquals(listOf("a", "ab"), reports)
        }
    }

    @Test
    fun searchKeyStartsTheSearchAndTheCrossClearsTheText() {
        var value by mutableStateOf("Lake")

        componentTest(
            content = {
                GlassSearchField(
                    value = value,
                    onValueChange = { value = it.also(reports::add) },
                    hint = "Search",
                    onSearch = { reports += "search" },
                    onClear = { value = "" }
                )
            }
        ) {
            onNode(hasSetTextAction()).performImeAction()
            press("Clear")

            assertEquals("", typedText())
            assertEquals(listOf("search"), reports)
        }
    }

    /** Enter may come in the same frame as the last letter. */
    @Test
    fun textIsReportedBeforeTheSearchThatFollowsItAtOnce() {
        var value by mutableStateOf("")

        componentTest(
            content = {
                GlassSearchField(
                    value = value,
                    onValueChange = { value = it.also(reports::add) },
                    hint = "Search",
                    onSearch = { reports += "search" },
                    onClear = { value = "" }
                )
            }
        ) {
            val actions = onNode(hasSetTextAction()).fetchSemanticsNode().config

            runOnUiThread {
                actions[SemanticsActions.InsertTextAtCursor].action?.invoke(AnnotatedString("sea"))
                actions[SemanticsActions.OnImeAction].action?.invoke()
            }
            waitForIdle()

            assertEquals(listOf("sea", "search"), reports)
        }
    }

    @Composable
    private fun Field(value: String, onValueChange: (String) -> Unit) {
        GlassTextField(value = value, onValueChange = onValueChange, label = "Name")
    }

    private fun ComposeUiTest.type(text: String) {
        onNode(hasSetTextAction()).performTextInput(text)
        waitForIdle()
    }

    private fun ComposeUiTest.typedText(): String =
        onNode(hasSetTextAction()).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
}