package org.kimoteru.wallify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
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
import org.jetbrains.skiko.hostOs
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.WindowSizes
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshRequests
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.presentation.settings.isDarkTheme
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi

private const val WINDOW_SAVE_DELAY_MILLIS = 500L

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
    val minimumWidth = windowSizes.minimumWidth(requestedWindowType)
    val title = stringResource(Res.string.app_name)

    // F5 and Cmd/Ctrl+R refresh the list on screen: `AppTheme` hands the requests to the refresh line of the lists.
    val refreshRequests = rememberRefreshRequests()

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
        // macOS keeps its system window with a transparent title bar; elsewhere the app draws the frame itself.
        undecorated = !hostOs.isMacOS,
        onPreviewKeyEvent = { event ->
            event.isRefresh().also { isRefresh ->
                if (isRefresh) refreshRequests.request()
            }
        }
    ) {
        MinimumSizeEffect(minimumWidth, windowSizes.minHeight)

        LifecycleController(
            lifecycleRegistry = lifecycle,
            windowState = windowState,
            windowInfo = LocalWindowInfo.current
        )

        val isDarkTheme = uiState.themeMode.isDarkTheme()

        if (hostOs.isMacOS) MacTitleBarEffect(isDarkTheme)

        AppTheme(
            isDarkTheme = isDarkTheme,
            languageTag = uiState.languageTag,
            photoGridMode = uiState.photoLayout.gridMode,
            photoGridColumns = uiState.photoColumns,
            windowTypeOverride = requestedWindowType,
            refreshRequests = refreshRequests
        ) {
            val appColor = AppTheme.color

            if (hostOs.isMacOS) {
                // The window content is drawn under the transparent title bar, so it starts below it.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(appColor.basic.background)
                        .padding(top = windowSizes.titleBarHeight)
                ) {
                    RootGraphUi(component = rootComponent)
                }
            } else {
                WindowFrame(
                    windowState = windowState,
                    title = title,
                    minSize = DpSize(minimumWidth, windowSizes.minHeight),
                    onClose = closeWindow
                ) {
                    RootGraphUi(component = rootComponent)
                }
            }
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
private fun FrameWindowScope.MacTitleBarEffect(isDarkTheme: Boolean) {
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

private fun KeyEvent.isRefresh(): Boolean {
    val isReload = key == Key.R && (isCtrlPressed || isMetaPressed)

    return type == KeyEventType.KeyDown && (key == Key.F5 || isReload)
}