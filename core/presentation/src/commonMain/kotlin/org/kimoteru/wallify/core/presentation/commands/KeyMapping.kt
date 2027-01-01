package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.presentation.commands.KeyModifier.Alt
import org.kimoteru.wallify.core.presentation.commands.KeyModifier.Ctrl
import org.kimoteru.wallify.core.presentation.commands.KeyModifier.Meta
import org.kimoteru.wallify.core.presentation.commands.KeyModifier.Shift

val MacKeyMapping = KeyMapping(
    modifierNames = mapOf(Ctrl to "⌃", Alt to "⌥", Shift to "⇧", Meta to "⌘"),
    shortcuts = commonShortcuts(Meta) + listOf(
        Shortcut(Key.LeftBracket, "[", Meta) to AppCommand.Back,
        Shortcut(Key.F, "F", Ctrl, Meta) to AppCommand.FullScreen
    )
)

/** For Linux too. */
val WindowsKeyMapping = KeyMapping(
    modifierNames = mapOf(Ctrl to "Ctrl+", Alt to "Alt+", Shift to "Shift+", Meta to "Win+"),
    shortcuts = commonShortcuts(Ctrl) + listOf(
        Shortcut(Key.DirectionLeft, "←", Alt) to AppCommand.Back,
        Shortcut(Key.F11, "F11") to AppCommand.FullScreen
    )
)

/** [main] is the key the system presses its shortcuts with. */
private fun commonShortcuts(main: KeyModifier): List<Pair<Shortcut, AppCommand>> = listOf(
    Shortcut(Key.D, "D", main) to AppCommand.Download,
    Shortcut(Key.S, "S", main) to AppCommand.Download,
    Shortcut(Key.I, "I", main) to AppCommand.SetWallpaper,
    Shortcut(Key.O, "O", main) to AppCommand.OpenSource,
    Shortcut(Key.S, "S", main, Shift) to AppCommand.Share,
    Shortcut(Key.W, "W", main) to AppCommand.CloseWindow,

    Shortcut(Key.R, "R", main) to AppCommand.Refresh,
    Shortcut(Key.F5, "F5") to AppCommand.Refresh,
    // «+» is «=» with Shift on most keyboards and a key of its own on the number pad.
    Shortcut(Key.Equals, "+", main) to AppCommand.ZoomIn,
    Shortcut(Key.Equals, "+", main, Shift) to AppCommand.ZoomIn,
    Shortcut(Key.Plus, "+", main) to AppCommand.ZoomIn,
    Shortcut(Key.Plus, "+", main, Shift) to AppCommand.ZoomIn,
    Shortcut(Key.NumPadAdd, "+", main) to AppCommand.ZoomIn,
    Shortcut(Key.Minus, "−", main) to AppCommand.ZoomOut,
    Shortcut(Key.NumPadSubtract, "−", main) to AppCommand.ZoomOut,
    Shortcut(Key.Zero, "0", main) to AppCommand.ZoomReset,

    Shortcut(Key.F, "F", main) to AppCommand.Search,
    Shortcut(Key.One, "1", main) to AppCommand.Feed,
    Shortcut(Key.Two, "2", main) to AppCommand.Topics,
    Shortcut(Key.Three, "3", main) to AppCommand.Collections,
    Shortcut(Key.Four, "4", main) to AppCommand.Random,
    Shortcut(Key.Five, "5", main) to AppCommand.Studio,
    Shortcut(Key.J, "J", main) to AppCommand.Downloads,
    Shortcut(Key.Comma, ",", main) to AppCommand.Settings,

    Shortcut(Key.M, "M", main) to AppCommand.Minimize
)

/**
 * Which keys run which command. A command may have several, the menus show the first one. A Russian layout needs
 * nothing of its own: with Cmd or Ctrl held the system reports the Latin key.
 */
class KeyMapping internal constructor(
    private val modifierNames: Map<KeyModifier, String>,
    private val shortcuts: List<Pair<Shortcut, AppCommand>>
) {
    fun commandOf(event: KeyEvent): AppCommand? {
        val modifiers = event.modifiers()
        val pressed = shortcuts.find { (shortcut, _) ->
            shortcut.key == event.key && shortcut.modifiers == modifiers
        }

        return if (event.type == KeyEventType.KeyDown) pressed?.second else null
    }

    fun shortcutOf(command: AppCommand): Shortcut = shortcuts.first { (_, mapped) -> mapped == command }.first

    fun textOf(command: AppCommand): String {
        val shortcut = shortcutOf(command)
        val modifiers = shortcut.modifiers.sorted().map(modifierNames::getValue)

        return modifiers.joinToString(separator = String.Empty) + shortcut.keyName
    }
}

class Shortcut(
    val key: Key,
    val keyName: String,
    vararg modifiers: KeyModifier
) {
    val modifiers: Set<KeyModifier> = modifiers.toSet()
}

/** In the order the systems write them. [Meta] is Cmd on macOS and the Windows key elsewhere. */
enum class KeyModifier { Ctrl, Alt, Shift, Meta }

private fun KeyEvent.modifiers(): Set<KeyModifier> = buildSet {
    if (isCtrlPressed) add(Ctrl)
    if (isAltPressed) add(Alt)
    if (isShiftPressed) add(Shift)
    if (isMetaPressed) add(Meta)
}