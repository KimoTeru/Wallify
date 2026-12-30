package org.kimoteru.wallify.core.designsystem.ui.adaptive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.window.core.layout.WindowSizeClass
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

enum class WindowType {
    Compact,
    Medium,
    Expanded
}

val WindowType.navigationPadding: PaddingValues
    @Composable
    get() {
        val appSize = AppTheme.size
        val appPadding = AppTheme.padding
        // In landscape the camera sits on the start edge, where the status bar was in portrait.
        val safeStart = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Start)
            .asPaddingValues()
            .calculateStartPadding(LocalLayoutDirection.current)

        return when (this) {
            WindowType.Compact -> PaddingValues(
                start = safeStart,
                bottom = appSize.navigation.dockHeight + appSize.navigation.dockInset
            )
            WindowType.Medium, WindowType.Expanded -> PaddingValues(
                start = safeStart,
                bottom = appSize.navigation.railWidth + appPadding.medium
            )
        }
    }

/** `null` means "follow the window". */
val LocalWindowTypeOverride = staticCompositionLocalOf<WindowType?> { null }

@Composable
fun rememberWindowType(): WindowType {
    val override = LocalWindowTypeOverride.current
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass

    return override ?: windowSizeClass.toWindowType()
}

internal fun WindowSizeClass.toWindowType(): WindowType = when {
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> WindowType.Expanded
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> WindowType.Medium
    else -> WindowType.Compact
}

internal val WindowSizeClass.hasRoomForTwoColumns: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)

/** For two columns of text; a screen of cards needs no such check, its grid counts the columns itself. */
@Composable
fun rememberIsWideWindow(): Boolean {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    return windowSizeClass.hasRoomForTwoColumns && rememberWindowType() == WindowType.Expanded
}

/** By the height, not the width class, so a wide tablet keeps its tall header. */
@Composable
fun rememberIsShortWindow(): Boolean {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    return !windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
}