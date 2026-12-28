package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppCommandsTest {

    private val commands = AppCommands(modifierName = "⌘", shiftName = "⇧")
    private val runs = mutableListOf<String>()

    @Test
    fun everyCommandHasKeysOfItsOwn() {
        AppCommand.entries.forEach { command ->
            assertEquals(command, AppCommand.of(key = command.key, char = null, isShift = command.isShift))
        }
    }

    @Test
    fun russianLettersRunTheSameCommands() {
        assertEquals(AppCommand.Download, AppCommand.of(key = Key.Unknown, char = 'ы', isShift = false))
        assertEquals(AppCommand.FullScreen, AppCommand.of(key = Key.Unknown, char = 'А', isShift = true))
        assertNull(AppCommand.of(key = Key.Unknown, char = 'ю', isShift = false))
    }

    @Test
    fun plusIsTheSameWithAndWithoutShift() {
        listOf(true, false).forEach { isShift ->
            assertEquals(AppCommand.ZoomIn, AppCommand.of(key = Key.Equals, char = null, isShift = isShift))
        }
    }

    @Test
    fun commandNobodyHasIsNotRun() {
        assertFalse(commands.isAvailable(AppCommand.Download))
        assertFalse(commands.run(AppCommand.Download))
    }

    @Test
    fun screenGoesBeforeTheAppAndADialogBeforeTheScreen() {
        val screen = handler("screen")
        val dialog = handler("dialog")
        commands.add(screen)
        commands.add(dialog)
        commands.add(handler("app", isFallback = true))

        commands.run(AppCommand.Back)
        commands.remove(dialog)
        commands.run(AppCommand.Back)
        commands.remove(screen)
        commands.run(AppCommand.Back)

        assertEquals(listOf("dialog", "screen", "app"), runs)
    }

    @Test
    fun awaitedCommandRunsOnceOnTheOpenedScreen() {
        commands.runWhenOpened(AppCommand.Back)
        commands.add(handler("app", isFallback = true))
        assertTrue(runs.isEmpty())

        commands.add(handler("opened"))
        commands.add(handler("next"))

        assertEquals(listOf("opened"), runs)
    }

    @Test
    fun shortcutIsWrittenWithTheKeysOfTheComputer() {
        assertEquals("⌘S", commands.shortcutOf(AppCommand.Download))
        assertEquals("⌘⇧F", commands.shortcutOf(AppCommand.FullScreen))
    }

    private fun handler(name: String, isFallback: Boolean = false) =
        AppCommands.Handler(AppCommand.Back, isFallback) { runs += name }
}