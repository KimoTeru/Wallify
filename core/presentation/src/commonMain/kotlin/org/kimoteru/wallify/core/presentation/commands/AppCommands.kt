package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import org.kimoteru.wallify.core.common.extensions.Empty

/**
 * A screen adds its own commands while it is shown, so the menu bar and the keys need not know which screen is open.
 */
@Stable
class AppCommands(private val modifierName: String, private val shiftName: String) {

    private val handlers = mutableStateListOf<State<Map<AppCommand, () -> Unit>>>()

    private var awaited: AppCommand? = null

    fun isAvailable(command: AppCommand): Boolean = handlers.any { handler -> command in handler.value }

    /** `false` if nothing on screen has [command]. */
    fun run(command: AppCommand): Boolean {
        val onRun = handlers.lastOrNull { handler -> command in handler.value }?.value?.get(command)
        onRun?.invoke()

        return onRun != null
    }

    fun runWhenOpened(command: AppCommand) {
        awaited = command
    }

    fun shortcutOf(command: AppCommand): String =
        modifierName + (if (command.isShift) shiftName else String.Empty) + command.keyName

    internal fun add(handler: State<Map<AppCommand, () -> Unit>>) {
        handlers += handler

        val onRun = awaited?.let { command -> handler.value[command] }
        if (onRun != null) {
            awaited = null
            onRun()
        }
    }

    internal fun remove(handler: State<Map<AppCommand, () -> Unit>>) {
        handlers -= handler
    }
}

/** `null` where there is neither a menu bar nor keys (Android, a test of a screen). */
val LocalAppCommands = staticCompositionLocalOf<AppCommands?> { null }

class CommandScope internal constructor() {

    internal val commands = mutableMapOf<AppCommand, () -> Unit>()

    fun on(command: AppCommand, onRun: () -> Unit) {
        commands[command] = onRun
    }
}

/**
 * All the commands of a screen in one call. The last opened screen that has a command runs it: a dialog goes before the
 * screen under it, a screen before the app. A change of [commands] does not move the screen in this order.
 */
@Composable
fun CommandHandler(commands: CommandScope.() -> Unit) {
    val appCommands = LocalAppCommands.current ?: return
    val handler = rememberUpdatedState<Map<AppCommand, () -> Unit>>(CommandScope().apply(commands).commands)

    DisposableEffect(appCommands, handler) {
        appCommands.add(handler)

        onDispose { appCommands.remove(handler) }
    }
}