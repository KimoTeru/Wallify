package org.kimoteru.wallify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import java.awt.Dimension
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.extensions.times3
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.WindowSizes
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.RefreshRequests
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshRequests
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.core.presentation.settings.isDarkTheme
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi

/** How long the window must rest before its new size and place are written. */
private const val WINDOW_SAVE_DELAY_MILLIS = 500L

/** The window of the app: keeps its stored geometry, takes the keys of the commands and draws the root graph. */
@Composable
internal fun ApplicationScope.AppWindow(
    rootComponent: RootGraphComponent,
    lifecycle: LifecycleRegistry,
    geometrySaver: WindowGeometrySaver,
    geometry: WindowGeometry
) {
    val windowState = rememberWindowState(geometry)
    val uiState = rootComponent.getUiState()
    val requestedWindowType = uiState.screenLayout.windowType
    val windowSizes = AppTheme.size.window
    val minSize = DpSize(windowSizes.minimumWidth(requestedWindowType), windowSizes.minHeight)
    val title = stringResource(Res.string.app_name)

    // F5 and Cmd/Ctrl+R refresh the list on screen: `AppTheme` hands the requests to the refresh line of the lists.
    val refreshRequests = rememberRefreshRequests()
    val commands = remember(uiState.hasCommandKey) { appCommands(uiState.hasCommandKey) }

    WindowWidthByLayoutEffect(windowState, uiState.isSettingsLoaded, requestedWindowType, windowSizes)
    SaveWindowEffect(windowState, geometrySaver)

    val closeWindow = {
        geometrySaver.saveBlocking(windowState)
        exitApplication()
    }

    Window(
        onCloseRequest = closeWindow,
        state = windowState,
        title = title,
        // The system frame stays with a transparent title bar; without it the app draws the frame itself.
        undecorated = !uiState.hasSystemFrame,
        onPreviewKeyEvent = { event -> event.toAppCommand(uiState.hasCommandKey)?.let(commands::run) == true },
        onKeyEvent = { event -> event.isBack() && commands.run(AppCommand.Back) }
    ) {
        MinimumSizeEffect(minSize.width, minSize.height)

        LifecycleController(
            lifecycleRegistry = lifecycle,
            windowState = windowState,
            windowInfo = LocalWindowInfo.current
        )

        ThemedContent(
            rootComponent = rootComponent,
            uiState = uiState,
            windowState = windowState,
            minSize = minSize,
            refreshRequests = refreshRequests,
            commands = commands,
            onClose = closeWindow
        )
    }
}

/** The root graph in the theme chosen in the settings, with the commands of the window and its frame or menu bar. */
@Composable
private fun FrameWindowScope.ThemedContent(
    rootComponent: RootGraphComponent,
    uiState: UiState,
    windowState: WindowState,
    minSize: DpSize,
    refreshRequests: RefreshRequests,
    commands: AppCommands,
    onClose: () -> Unit
) {
    val isDarkTheme = uiState.themeMode.isDarkTheme()

    if (uiState.hasSystemFrame) SystemTitleBarEffect(isDarkTheme)

    AppTheme(
        isDarkTheme = isDarkTheme,
        languageTag = uiState.languageTag,
        animationFactor = uiState.animationSpeed.factor,
        motion = uiState.motion,
        haptics = uiState.haptics,
        glassLook = uiState.glassLook,
        photoGridMode = uiState.photoLayout.gridMode,
        photoGridColumns = uiState.photoColumns,
        windowTypeOverride = uiState.screenLayout.windowType,
        refreshRequests = refreshRequests,
        windowCaption = rememberWindowCaption(windowState, uiState.hasSystemFrame)
    ) {
        CompositionLocalProvider(LocalAppCommands provides commands) {
            WindowCommands(windowState = windowState, refreshRequests = refreshRequests, onClose = onClose)

            if (uiState.hasSystemFrame) {
                SystemMenuBar(commands = commands)

                RootGraphUi(component = rootComponent)
            } else {
                WindowFrame(windowState = windowState, minSize = minSize, commands = commands, onClose = onClose) {
                    RootGraphUi(component = rootComponent)
                }
            }
        }
    }
}

/**
 * The corner the window buttons take: the system ones if [hasSystemFrame], where the transparent title bar also
 * moves the window, and the app's own otherwise ([WindowFrame]). The system hides its buttons in full screen.
 */
@Composable
private fun FrameWindowScope.rememberWindowCaption(
    windowState: WindowState,
    hasSystemFrame: Boolean
): WindowCaption {
    val appPadding = AppTheme.padding
    val windowSizes = AppTheme.size.window

    val isFullscreen = windowState.placement == WindowPlacement.Fullscreen

    return remember(window, windowState, hasSystemFrame, isFullscreen, windowSizes, appPadding) {
        when {
            hasSystemFrame && isFullscreen -> WindowCaption()

            hasSystemFrame -> WindowCaption(
                height = windowSizes.titleBarHeight,
                startWidth = windowSizes.systemButtonsWidth
            )

            else -> WindowCaption(
                height = windowSizes.titleBarHeight,
                startWidth = windowSizes.titleButtonWidth + appPadding.medium,
                endWidth = windowSizes.titleButtonWidth.times3 + appPadding.medium,
                dragModifier = Modifier.windowDrag(window, windowState)
            )
        }
    }
}

/**
 * Picking a screen layout in the settings gives the window a width of that layout. The first value read from the
 * settings is only the starting point, so the saved window size is kept at the start.
 */
@Composable
private fun WindowWidthByLayoutEffect(
    windowState: WindowState,
    isSettingsLoaded: Boolean,
    requestedWindowType: WindowType?,
    windowSizes: WindowSizes
) {
    val currentLoaded by rememberUpdatedState(isSettingsLoaded)
    val currentType by rememberUpdatedState(requestedWindowType)

    LaunchedEffect(windowState) {
        snapshotFlow { currentLoaded to currentType }
            .filter { (isLoaded, _) -> isLoaded }
            .map { (_, windowType) -> windowType }
            .distinctUntilChanged()
            .drop(1)
            .collect { windowType ->
                // Automatic layout (null) keeps the window as it is.
                val width = when (windowType) {
                    WindowType.Compact -> windowSizes.compactWidth
                    WindowType.Medium -> windowSizes.mediumWidth
                    WindowType.Expanded -> windowSizes.expandedWidth
                    null -> return@collect
                }

                windowState.placement = WindowPlacement.Floating
                windowState.size = DpSize(
                    width = width.coerceAtLeast(windowSizes.minimumWidth(windowType)),
                    height = windowState.size.height
                )
            }
    }
}

/** Resizing fires many changes; the geometry is written once the user stops. */
@OptIn(FlowPreview::class)
@Composable
private fun SaveWindowEffect(windowState: WindowState, geometrySaver: WindowGeometrySaver) {
    LaunchedEffect(windowState) {
        snapshotFlow { Triple(windowState.size, windowState.position, windowState.placement) }
            .debounce(WINDOW_SAVE_DELAY_MILLIS)
            .collect { geometrySaver.save(windowState) }
    }
}

/**
 * The window cannot be made smaller than the screens can lay out; a forced layout needs the room of its navigation.
 */
private fun WindowSizes.minimumWidth(windowType: WindowType?): Dp = when (windowType) {
    WindowType.Medium -> mediumMinWidth
    WindowType.Expanded -> expandedMinWidth
    WindowType.Compact, null -> minWidth
}

/** A window already below the new minimum is enlarged by the platform. */
@Composable
private fun FrameWindowScope.MinimumSizeEffect(minimumWidth: Dp, minimumHeight: Dp) {
    LaunchedEffect(minimumWidth, minimumHeight) {
        window.minimumSize = Dimension(minimumWidth.value.toInt(), minimumHeight.value.toInt())
    }
}

/** The title bar is transparent without a title text and the window buttons are in the tone of the scheme. */
@Composable
private fun FrameWindowScope.SystemTitleBarEffect(isDarkTheme: Boolean) {
    val rootPane = window.rootPane

    // The same for every theme and set during the first composition, before the window is shown: changed on a shown
    // window, they make macOS recompute the frame and the stored size drifts.
    remember(window) {
        rootPane.putClientProperty("apple.awt.fullWindowContent", true)
        rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
        rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
    }

    LaunchedEffect(isDarkTheme) {
        rootPane.putClientProperty(
            "apple.awt.windowAppearance",
            if (isDarkTheme) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
        )
    }
}