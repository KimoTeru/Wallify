package org.kimoteru.wallify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import java.awt.Desktop
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.AppMenu

private val GroupStarts = setOf(AppCommand.CloseWindow, AppCommand.ZoomIn, AppCommand.Feed)

/**
 * Where the system has no menu bar it would take a strip of the window: there the commands open from a button in its
 * corner ([WindowFrame]). The keys are handled by the window ([toAppCommand]) before the menu, so nothing runs twice.
 */
@Composable
internal fun FrameWindowScope.SystemMenuBar(commands: AppCommands) {
    MenuBar {
        AppMenu.entries.forEach { menu ->
            Menu(text = stringResource(menu.label)) {
                AppCommand.entries.filter { command -> command.menu == menu }.forEach { command ->
                    if (command in GroupStarts) Separator()

                    Item(
                        text = stringResource(command.label),
                        enabled = commands.isAvailable(command),
                        shortcut = KeyShortcut(key = command.key, meta = true, shift = command.isShift),
                        onClick = { commands.run(command) }
                    )
                }
            }
        }
    }

    // The first menu, with the name of the app, belongs to the system: it only asks what to open.
    DisposableEffect(commands) {
        val desktop = Desktop.getDesktop()
        desktop.setAboutHandler { commands.run(AppCommand.Settings) }
        desktop.setPreferencesHandler { commands.run(AppCommand.Settings) }

        onDispose {
            desktop.setAboutHandler(null)
            desktop.setPreferencesHandler(null)
        }
    }
}