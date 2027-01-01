package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppCommandsTest {

    private val commands = AppCommands(MacKeyMapping)
    private val runs = mutableListOf<String>()

    @Test
    fun commandNobodyHasIsNotRun() {
        assertFalse(commands.isAvailable(AppCommand.Download))
        assertFalse(commands.run(AppCommand.Download))
    }

    @Test
    fun screenGoesBeforeTheAppAndADialogBeforeTheScreen() {
        val screen = handler("screen")
        val dialog = handler("dialog")
        listOf(handler("app"), screen, dialog).forEach(commands::add)

        commands.run(AppCommand.Back)
        commands.remove(dialog)
        commands.run(AppCommand.Back)
        commands.remove(screen)
        commands.run(AppCommand.Back)

        assertEquals(listOf("dialog", "screen", "app"), runs)
    }

    @Test
    fun appThatGetsACommandLaterStaysBehindTheScreen() {
        val app = mutableStateOf<Map<AppCommand, () -> Unit>>(emptyMap())
        commands.add(app)
        commands.add(handler("screen"))

        app.value = mapOf(AppCommand.Back to { runs += "app" }, AppCommand.Feed to { runs += "feed" })
        commands.run(AppCommand.Back)
        commands.run(AppCommand.Feed)

        assertEquals(listOf("screen", "feed"), runs)
    }

    @Test
    fun awaitedCommandRunsOnceOnTheOpenedScreen() {
        commands.add(handler("app"))
        commands.runWhenOpened(AppCommand.Back)
        assertTrue(runs.isEmpty())

        commands.add(handler("opened"))
        commands.add(handler("next"))

        assertEquals(listOf("opened"), runs)
    }

    private fun handler(name: String): State<Map<AppCommand, () -> Unit>> =
        mutableStateOf(mapOf(AppCommand.Back to { runs += name }))
}