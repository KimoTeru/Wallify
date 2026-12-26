package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * Space that the navigation takes at the start and at the bottom of the screen content, the camera cutout on the
 * start edge included (`WindowType.navigationPadding`). The navigation host provides it, screens read it through
 * [rememberScreenPadding] so lists scroll under the dock and stop clear of it at the end. `null` without a host: the
 * screen itself reaches the start edge of the window.
 */
val LocalNavigationPadding = compositionLocalOf<PaddingValues?> { null }

/** Margins of a screen: its own gutter plus the system bars, the camera cutout and the navigation. */
@Immutable
data class ScreenPadding(
    val start: Dp,
    val top: Dp,
    val end: Dp,
    val bottom: Dp
) {
    /** Margins of a header placed above a list: no bottom margin, the list brings its own. */
    val header: PaddingValues
        get() = PaddingValues(start = start, top = top, end = end)

    /** Margins of everything inside one scrolling container. */
    val full: PaddingValues
        get() = PaddingValues(start = start, top = top, end = end, bottom = bottom)

    /** Margins of a list under a header: [gap] separates it from the header. */
    fun list(gap: Dp): PaddingValues = PaddingValues(start = start, top = gap, end = end, bottom = bottom)
}

@Composable
fun rememberScreenPadding(gutter: Dp = AppTheme.padding.medium): ScreenPadding {
    val layoutDirection = LocalLayoutDirection.current
    val systemBars = WindowInsets.systemBars.asPaddingValues()
    // On its side the phone has the camera on one side edge and may have the navigation buttons on the other.
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val navigation = LocalNavigationPadding.current
        ?: PaddingValues(start = sides.calculateStartPadding(layoutDirection))

    return ScreenPadding(
        start = gutter + navigation.calculateStartPadding(layoutDirection),
        top = gutter + systemBars.calculateTopPadding() + navigation.calculateTopPadding(),
        end = gutter + sides.calculateEndPadding(layoutDirection) + navigation.calculateEndPadding(layoutDirection),
        bottom = gutter + systemBars.calculateBottomPadding() + navigation.calculateBottomPadding()
    )
}