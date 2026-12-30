package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface

/**
 * The menus of the app in one panel, for a window without a menu bar (Windows, Linux). It lies over the whole window:
 * a press beside the panel, Esc and any item close it. [contentPadding] puts the panel under its button. An item whose
 * command nobody on screen has is dimmed.
 */
@Composable
fun CommandMenu(
    modifier: Modifier = Modifier,
    commands: AppCommands,
    contentPadding: PaddingValues,
    onDismiss: () -> Unit
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    // Esc is taken by the focus and not by a back handler: that one would take the place of «Back» of the screen here.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onKeyEvent { event ->
                val isEscape = event.type == KeyEventType.KeyDown && event.key == Key.Escape
                if (isEscape) currentOnDismiss()
                isEscape
            }
            .focusRequester(focusRequester)
            .focusable()
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .padding(contentPadding)
    ) {
        CommandMenuPanel(
            commands = commands,
            onDismiss = onDismiss
        )
    }
}

/** The panel of the menu: the name of each menu with its commands under it. */
@Composable
private fun CommandMenuPanel(
    commands: AppCommands,
    onDismiss: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = Modifier
            .enteringBlock()
            .width(appSize.panel.inspectorWidth)
            // The panel lies outside the blur of the screens, so it is solid.
            .glassSurface(level = GlassLevel.Solid, shape = RoundedCornerShape(appCorner.medium))
            // A press between the items is not a press beside the panel.
            .pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState())
            .padding(appPadding.small)
    ) {
        AppMenu.entries.forEach { menu ->
            Text(
                modifier = Modifier.padding(horizontal = appPadding.small, vertical = appPadding.smallExtra),
                text = stringResource(menu.label).uppercase(),
                style = appTypography.caps.semiBold,
                color = appColor.text.subtitle
            )

            AppCommand.entries.filter { command -> command.menu == menu }.forEach { command ->
                CommandItem(
                    label = stringResource(command.label),
                    keys = commands.shortcutOf(command),
                    isEnabled = commands.isAvailable(command),
                    onClick = {
                        onDismiss()
                        commands.run(command)
                    }
                )
            }
        }
    }
}

/** One command of the menu with its keys, dimmed while nobody on screen has it. */
@Composable
private fun CommandItem(
    label: String,
    keys: String,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isEnabled) appAlpha.full else appAlpha.medium)
            .clip(RoundedCornerShape(appCorner.small))
            .debouncedClickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
            .padding(appPadding.small),
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = appTypography.h6.medium,
            color = appColor.text.title
        )

        Text(text = keys, style = appTypography.h6.medium, color = appColor.text.subtitle)
    }
}