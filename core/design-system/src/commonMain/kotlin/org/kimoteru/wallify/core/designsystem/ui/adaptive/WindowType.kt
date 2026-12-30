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

/** Width class of the current window: phone, foldable / small tablet, desktop / large tablet. */
enum class WindowType {
    Compact,
    Medium,
    Expanded
}

/**
 * The room the floating navigation takes over the screens, always below: the dock on a phone, the button of the folded
 * rail on wider windows, so the end of a list can be scrolled clear of it. The camera cutout on the start edge is
 * included.
 */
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

/**
 * Layout the user forced instead of the one the window width suggests; `null` means "follow the window".
 * The root provides it from the settings, [rememberWindowType] honors it, so every screen follows.
 */
val LocalWindowTypeOverride = staticCompositionLocalOf<WindowType?> { null }

/**
 * Current [WindowType]: the forced layout when the user chose one, otherwise from the window width.
 * Recomposes when the window is resized or rotated, so it also works on desktop.
 */
@Composable
fun rememberWindowType(): WindowType {
    val override = LocalWindowTypeOverride.current
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass

    return override ?: windowSizeClass.toWindowType()
}

/** The layout of a window of this size class, chosen by its width. */
internal fun WindowSizeClass.toWindowType(): WindowType = when {
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> WindowType.Expanded
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> WindowType.Medium
    else -> WindowType.Compact
}

/** Whether a window of this size class is wide enough for two columns of text. */
internal val WindowSizeClass.hasRoomForTwoColumns: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)

/**
 * The window has room for two columns of text beside the rail: a full desktop window, wider than the start of
 * [WindowType.Expanded]. A screen of cards needs no such check, its grid counts the columns itself.
 */
@Composable
fun rememberIsWideWindow(): Boolean {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    return windowSizeClass.hasRoomForTwoColumns && rememberWindowType() == WindowType.Expanded
}

/**
 * The window is too short for a tall header: a phone turned sideways. Height below the medium
 * breakpoint, not the width class, so a wide tablet keeps its title.
 */
@Composable
fun rememberIsShortWindow(): Boolean {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    return !windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
}