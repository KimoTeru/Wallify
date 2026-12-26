package org.kimoteru.wallify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import java.awt.Desktop
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.RefreshRequests
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.AppMenu
import org.kimoteru.wallify.core.presentation.commands.CommandHandler

/** The commands a separator of the menu goes before. */
private val GroupStarts = setOf(AppCommand.CloseWindow, AppCommand.ZoomIn, AppCommand.Feed)

/** What the window itself does. */
@Composable
internal fun WindowCommands(
    windowState: WindowState,
    refreshRequests: RefreshRequests,
    onClose: () -> Unit
) {
    CommandHandler(AppCommand.Refresh, isFallback = true) { refreshRequests.request() }
    CommandHandler(AppCommand.CloseWindow, isFallback = true, onRun = onClose)
    CommandHandler(AppCommand.Minimize, isFallback = true) { windowState.isMinimized = true }
    CommandHandler(AppCommand.FullScreen, isFallback = true) {
        windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
            WindowPlacement.Floating
        } else {
            WindowPlacement.Fullscreen
        }
    }
}

/**
 * The menu bar of the system, at the top of the screen. Where the system has none it would take a strip of the window:
 * there the same commands open from a button in its corner ([WindowFrame]). An item whose command nobody on screen has
 * is dimmed.
 *
 * The keys themselves are handled by the window ([toAppCommand]) before the menu sees them, so nothing runs twice.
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