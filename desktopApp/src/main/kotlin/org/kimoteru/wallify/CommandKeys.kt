package org.kimoteru.wallify

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands

/** The keys are written the way the system writes them in its own menus. */
internal fun appCommands(hasCommandKey: Boolean): AppCommands =
    if (hasCommandKey) {
        AppCommands(modifierName = "⌘", shiftName = "⇧")
    } else {
        AppCommands(modifierName = "Ctrl+", shiftName = "Shift+")
    }

/**
 * The command of the pressed keys: with Cmd if [hasCommandKey], with Ctrl otherwise (AltGr of Windows comes as Ctrl
 * with Alt and types a letter). F5 refreshes everywhere.
 */
internal fun KeyEvent.toAppCommand(hasCommandKey: Boolean): AppCommand? {
    val isKeyDown = type == KeyEventType.KeyDown
    val isModifierPressed = if (hasCommandKey) isMetaPressed && !isCtrlPressed else isCtrlPressed && !isMetaPressed
    val isShortcut = isKeyDown && isModifierPressed && !isAltPressed

    return when {
        isKeyDown && key == Key.F5 -> AppCommand.Refresh
        isShortcut -> AppCommand.of(key = key, char = utf16CodePoint.toChar(), isShift = isShiftPressed)
        else -> null
    }
}

/** Esc nobody else took (a dialog closes itself by it) leads back. */
internal fun KeyEvent.isBack(): Boolean = type == KeyEventType.KeyDown && key == Key.Escape