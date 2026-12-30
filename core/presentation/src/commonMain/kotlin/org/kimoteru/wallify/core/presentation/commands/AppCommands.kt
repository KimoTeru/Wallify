package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import org.kimoteru.wallify.core.common.extensions.Empty

/**
 * A screen adds its own commands while it is shown, so the menu bar and the keys need not know which screen is open.
 */
@Stable
class AppCommands(private val modifierName: String, private val shiftName: String) {

    private val handlers = mutableStateListOf<Handler>()

    private var awaited: AppCommand? = null

    fun isAvailable(command: AppCommand): Boolean = handlers.any { it.command == command }

    /** `false` if nothing on screen has [command]. */
    fun run(command: AppCommand): Boolean {
        val handler = handlers.lastOrNull { it.command == command && !it.isFallback }
            ?: handlers.lastOrNull { it.command == command }
            ?: return false

        handler.onRun()
        return true
    }

    fun runWhenOpened(command: AppCommand) {
        awaited = command
    }

    fun shortcutOf(command: AppCommand): String =
        modifierName + (if (command.isShift) shiftName else String.Empty) + command.keyName

    internal fun add(handler: Handler) {
        handlers += handler

        val isAwaited = handler.command == awaited && !handler.isFallback
        if (isAwaited) {
            awaited = null
            handler.onRun()
        }
    }

    internal fun remove(handler: Handler) {
        handlers -= handler
    }

    internal class Handler(val command: AppCommand, val isFallback: Boolean, val onRun: () -> Unit)
}

/** `null` where there is neither a menu bar nor keys (Android, a test of a screen). */
val LocalAppCommands = staticCompositionLocalOf<AppCommands?> { null }

/**
 * Of several handlers the last added one runs: a dialog goes before the screen under it. A handler of the whole app is
 * a fallback ([isFallback]): any screen goes before it.
 */
@Composable
fun CommandHandler(
    command: AppCommand,
    isEnabled: Boolean = true,
    isFallback: Boolean = false,
    onRun: () -> Unit
) {
    val commands = LocalAppCommands.current ?: return
    val currentOnRun = rememberUpdatedState(onRun)

    DisposableEffect(commands, command, isEnabled, isFallback) {
        val handler = AppCommands.Handler(command, isFallback) { currentOnRun.value() }
        if (isEnabled) commands.add(handler)

        onDispose { commands.remove(handler) }
    }
}