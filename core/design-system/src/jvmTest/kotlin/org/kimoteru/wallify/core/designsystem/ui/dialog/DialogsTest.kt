package org.kimoteru.wallify.core.designsystem.ui.dialog

import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

class DialogsTest {

    private val events = mutableListOf<String>()

    @Test
    fun everyButtonOfADialogHasItsAction() = componentTest(
        content = {
            DefaultDialog(
                title = "Leave?",
                description = "The changes are lost",
                primaryButtonText = "Stay",
                onPrimaryClick = { events += "stay" },
                secondaryButtonText = "Leave",
                onSecondaryClick = { events += "leave" },
                tertiaryButtonText = "Save",
                onTertiaryClick = { events += "save" },
                onBackClick = { events += "back" },
                headerContent = { Text("Header") },
                isNeedLargePaddingPrimaryButton = false,
                onDismiss = { events += "dismiss" },
                content = { Text("Body") }
            )
        }
    ) {
        listOf("Stay", "Leave", "Save", "Back").forEach(::press)
        assertEquals(listOf("stay", "leave", "save", "back"), events)

        listOf("Header", "Leave?", "The changes are lost", "Body").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun crossClosesTheDialogOnce() = componentTest(
        content = { DefaultDialog(title = "Leave?", onDismiss = { events += "dismiss" }) }
    ) {
        press("Close")

        assertEquals(listOf("dismiss"), events)
    }

    /** A press on the dialog itself must not close it. */
    @Test
    fun pressBesideTheDialogClosesIt() = componentTest(
        content = {
            DefaultDialogLayout(
                alignment = Alignment.BottomCenter,
                isVisibleCloseButton = false,
                onDismiss = { events += "dismiss" }
            ) { Text("Body") }
        }
    ) {
        waitForIdle()
        onNodeWithText("Body").performClick()
        waitForIdle()
        assertEquals(emptyList(), events)
        onAllNodesWithContentDescription("Close").assertCountEquals(0)

        forgetLastPress()
        onRoot().performMouseInput { click(topCenter) }
        waitForIdle()
        assertEquals(listOf("dismiss"), events)
    }

    @Test
    fun descriptionDialogTellsBothTexts() = componentTest(
        content = {
            DefaultDescriptionDialog(
                title = "Delete?",
                description = "The collection is gone",
                additionalDescription = "The photos stay",
                primaryButtonText = "Delete",
                onPrimaryClick = { events += "delete" },
                secondaryButtonText = "Keep",
                onSecondaryClick = { events += "keep" },
                onDismiss = { events += "dismiss" }
            )
        }
    ) {
        listOf("The collection is gone", "The photos stay").forEach { onNodeWithText(it).assertIsDisplayed() }
        press("Delete")
        press("Keep")

        assertEquals(listOf("delete", "keep"), events)
    }
}