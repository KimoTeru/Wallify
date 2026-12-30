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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNullComposable
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.CommandMenu
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu
import org.kimoteru.wallify.core.resources.generated.resources.window_maximize
import org.kimoteru.wallify.core.resources.generated.resources.window_minimize
import org.kimoteru.wallify.core.resources.generated.resources.window_restore

/**
 * Frame of a window without the system decorations: the app takes the whole window, and its own window buttons in the
 * colors of the theme lie over the top end corner and the button of the menu over the start one ([WindowCaption]). The
 * strip above the headers drags the window and a double click maximizes it, the bars of the screens do the same
 * ([windowDrag]). A window without a frame has no edges to grab, so [WindowResizeHandles] bring them back.
 * [minSize] is the smallest the window can be resized to.
 */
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

    val isMaximized = windowState.placement == WindowPlacement.Maximized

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
            isMaximized = isMaximized,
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

/** The button of the menu in the start corner and the commands of the app it opens. */
@Composable
private fun BoxScope.WindowMenu(commands: AppCommands) {
    val appSize = AppTheme.size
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

    MenuButton(
        modifier = Modifier.align(Alignment.TopStart),
        onClick = { isMenuOpen = !isMenuOpen }
    )
}

/** Opens the commands of the app ([CommandMenu]). */
@Composable
private fun MenuButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner

    Box(
        modifier = modifier
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomEnd = appCorner.mediumSpecial),
                edges = emptySet()
            )
    ) {
        WindowButton(
            icon = AppIcons.Menu,
            contentDescription = stringResource(Res.string.nav_menu),
            onClick = onClick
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
    val appCorner = AppTheme.corner

    Row(
        modifier = modifier
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomStart = appCorner.mediumSpecial),
                edges = emptySet()
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WindowButton(
            icon = AppIcons.Minimize,
            contentDescription = stringResource(Res.string.window_minimize),
            onClick = onMinimize
        )

        WindowButton(
            icon = if (isMaximized) AppIcons.Restore else AppIcons.CropSquare,
            contentDescription = stringResource(
                if (isMaximized) Res.string.window_restore else Res.string.window_maximize
            ),
            onClick = onToggleMaximize
        )

        WindowButton(
            icon = AppIcons.Close,
            contentDescription = stringResource(Res.string.common_close),
            isClose = true,
            onClick = onClose
        )
    }
}

/** One button of the frame, lit while the pointer is over it; [isClose] lights it in the color of a danger. */
@Composable
private fun WindowButton(
    icon: ImageVector,
    contentDescription: String,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isDangerLit = isHovered && isClose

    val background = when {
        isDangerLit -> appColor.basic.error
        isHovered -> appColor.basic.primary.withAlpha(appAlpha.small)
        else -> Color.Transparent
    }
    val tint = if (isDangerLit) appColor.text.reversed else appColor.text.title

    Box(
        modifier = Modifier
            .width(appSize.window.titleButtonWidth)
            .fillMaxHeight()
            .background(background)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            size = appSize.icon.small,
            isActive = isHovered
        )
    }
}