package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeysDown
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val WINDOW = "window"

/** The keys are pressed for real, with the modifiers held. */
@OptIn(ExperimentalTestApi::class)
class KeyMappingTest {

    @Test
    fun everyCommandIsRunByTheKeysItShows() = listOf(MacKeyMapping, WindowsKeyMapping).forEach { mapping ->
        AppCommand.entries.forEach { command ->
            val shortcut = mapping.shortcutOf(command)

            assertEquals(command, mapping.pressed(shortcut.key, *shortcut.modifiers.toTypedArray()))
        }
    }

    @Test
    fun photoIsDownloadedWithDAndWithTheUsualKeyOfSaving() = listOf(Key.D, Key.S).forEach { key ->
        assertEquals(AppCommand.Download, MacKeyMapping.pressed(key, KeyModifier.Meta))
        assertEquals(AppCommand.Download, WindowsKeyMapping.pressed(key, KeyModifier.Ctrl))
    }

    @Test
    fun wallpaperIsInstalledWithI() {
        assertEquals(AppCommand.SetWallpaper, MacKeyMapping.pressed(Key.I, KeyModifier.Meta))
        assertEquals(AppCommand.SetWallpaper, WindowsKeyMapping.pressed(Key.I, KeyModifier.Ctrl))
    }

    @Test
    fun keysOfAnotherSystemRunNothing() {
        assertNull(MacKeyMapping.pressed(Key.D, KeyModifier.Ctrl))
        assertNull(WindowsKeyMapping.pressed(Key.D, KeyModifier.Meta))
        assertNull(MacKeyMapping.pressed(Key.DirectionLeft, KeyModifier.Alt))
    }

    @Test
    fun letterWithoutTheModifierIsLeftToTheText() {
        assertNull(MacKeyMapping.pressed(Key.D))
        // AltGr of Windows comes as Ctrl with Alt and types a letter.
        assertNull(WindowsKeyMapping.pressed(Key.D, KeyModifier.Ctrl, KeyModifier.Alt))
    }

    @Test
    fun plusIsTheSameWithAndWithoutShift() {
        assertEquals(AppCommand.ZoomIn, MacKeyMapping.pressed(Key.Equals, KeyModifier.Meta))
        assertEquals(AppCommand.ZoomIn, MacKeyMapping.pressed(Key.Equals, KeyModifier.Meta, KeyModifier.Shift))
    }

    @Test
    fun keysAreWrittenTheWayOfTheSystem() {
        val shown = listOf(AppCommand.Download, AppCommand.Share, AppCommand.Back, AppCommand.FullScreen)

        assertEquals(listOf("⌘D", "⇧⌘S", "⌘[", "⌃⌘F"), shown.map(MacKeyMapping::textOf))
        assertEquals(listOf("Ctrl+D", "Ctrl+Shift+S", "Alt+←", "F11"), shown.map(WindowsKeyMapping::textOf))
    }

    private fun KeyModifier.key(): Key = when (this) {
        KeyModifier.Ctrl -> Key.CtrlLeft
        KeyModifier.Alt -> Key.AltLeft
        KeyModifier.Shift -> Key.ShiftLeft
        KeyModifier.Meta -> Key.MetaLeft
    }

    private fun KeyMapping.pressed(key: Key, vararg held: KeyModifier): AppCommand? {
        var command: AppCommand? = null

        runComposeUiTest {
            setContent {
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .testTag(WINDOW)
                        .onPreviewKeyEvent { event ->
                            command = commandOf(event) ?: command
                            false
                        }
                        .focusable()
                )
            }
            onNodeWithTag(WINDOW).requestFocus()
            onNodeWithTag(WINDOW).performKeyInput {
                withKeysDown(held.map { modifier -> modifier.key() }) {
                    pressKey(key)
                }
            }
        }

        return command
    }
}