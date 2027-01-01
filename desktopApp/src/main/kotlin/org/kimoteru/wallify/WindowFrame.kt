package org.kimoteru.wallify

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconClose
import org.kimoteru.wallify.core.designsystem.theme.icon.IconMaximize
import org.kimoteru.wallify.core.designsystem.theme.icon.IconMenu
import org.kimoteru.wallify.core.designsystem.theme.icon.IconMinimize
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.iconState
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNullComposable
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.CommandMenu
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu
import org.kimoteru.wallify.core.resources.generated.resources.window_maximize
import org.kimoteru.wallify.core.resources.generated.resources.window_minimize
import org.kimoteru.wallify.core.resources.generated.resources.window_restore

/** A window without a frame has no edges to grab, so [WindowResizeHandles] bring them back. */
@Composable
internal fun FrameWindowScope.WindowFrame(
    windowState: WindowState,
    minSize: DpSize,
    commands: AppCommands,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appBorderWidth = AppTheme.borderWidth

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appColor.basic.background)
            .border(appBorderWidth.small, appColor.glass.edge)
    ) {
        content()

        // The gutter above the headers has no controls, so the strip takes no press from the screens.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(appPadding.medium)
                .applyIfNotNullComposable { LocalWindowCaption.current.dragModifier }
        )

        // Under the buttons of the window: with the menu open it still can be minimized and closed.
        WindowMenu(commands = commands)

        WindowButtons(
            modifier = Modifier.align(Alignment.TopEnd),
            isMaximized = windowState.placement == WindowPlacement.Maximized,
            onMinimize = { windowState.isMinimized = true },
            onToggleMaximize = { windowState.toggleMaximized() },
            onClose = onClose
        )

        if (windowState.placement == WindowPlacement.Floating) {
            WindowResizeHandles(
                window = window,
                minWidth = minSize.width.value.toInt(),
                minHeight = minSize.height.value.toInt()
            )
        }
    }
}

@Composable
private fun BoxScope.WindowMenu(commands: AppCommands) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    var isMenuOpen by remember { mutableStateOf(false) }

    if (isMenuOpen) {
        CommandMenu(
            commands = commands,
            contentPadding = PaddingValues(
                start = appPadding.small,
                top = appSize.window.titleBarHeight + appPadding.small,
                bottom = appPadding.small
            ),
            onDismiss = { isMenuOpen = false }
        )
    }

    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomEnd = appCorner.mediumSpecial)
            )
    ) {
        WindowButton(
            icon = { IconMenu(modifier = Modifier.size(appSize.icon.small)) },
            contentDescription = stringResource(Res.string.nav_menu),
            onClick = { isMenuOpen = !isMenuOpen }
        )
    }
}

/** Photos scroll under the buttons, so they stand on a dense tone of their own. */
@Composable
private fun WindowButtons(
    modifier: Modifier = Modifier,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner

    val closeInteractions = remember { MutableInteractionSource() }
    val isCloseHovered by closeInteractions.collectIsHoveredAsState()

    Row(
        modifier = modifier
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomStart = appCorner.mediumSpecial)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WindowButton(
            icon = { IconMinimize(modifier = Modifier.size(appSize.icon.small)) },
            contentDescription = stringResource(Res.string.window_minimize),
            onClick = onMinimize
        )

        WindowButton(
            icon = { IconMaximize(modifier = Modifier.size(appSize.icon.small), isMaximized = isMaximized) },
            contentDescription = stringResource(
                if (isMaximized) Res.string.window_restore else Res.string.window_maximize
            ),
            onClick = onToggleMaximize
        )

        WindowButton(
            icon = {
                IconClose(
                    modifier = Modifier.size(appSize.icon.small),
                    tint = if (isCloseHovered) appColor.text.reversed else appColor.text.title
                )
            },
            contentDescription = stringResource(Res.string.common_close),
            hoverColor = appColor.basic.error,
            interactionSource = closeInteractions,
            onClick = onClose
        )
    }
}

@Composable
private fun WindowButton(
    icon: @Composable () -> Unit,
    contentDescription: String,
    hoverColor: Color = AppTheme.color.basic.primary.withAlpha(AppTheme.alpha.small),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: () -> Unit
) {
    val appSize = AppTheme.size

    val isHovered by interactionSource.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .width(appSize.window.titleButtonWidth)
            .fillMaxHeight()
            .background(if (isHovered) hoverColor else Color.Transparent)
            .hoverable(interactionSource)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .iconState(isActive = isHovered),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}