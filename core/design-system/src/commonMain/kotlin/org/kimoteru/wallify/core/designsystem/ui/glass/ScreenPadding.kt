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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption

/**
 * Space that the navigation takes at the start and at the bottom of the screen content, the camera cutout on the
 * start edge included (`WindowType.navigationPadding`). The navigation host provides it, screens read it through
 * [rememberScreenPadding] so lists scroll under the dock and stop clear of it at the end. `null` without a host: the
 * screen itself reaches the start edge of the window.
 */
val LocalNavigationPadding = compositionLocalOf<PaddingValues?> { null }

/**
 * Margins of a screen: its own gutter plus the system bars, the camera cutout and the navigation. A header stands in
 * the corners of the window and steps aside for the window buttons of a desktop: down ([underButtonsTop]) or, when it
 * is centered, sideways ([headerStart], [headerEnd]).
 */
@Immutable
data class ScreenPadding(
    val start: Dp,
    val top: Dp,
    val end: Dp,
    val bottom: Dp,
    val headerStart: Dp = start,
    val headerEnd: Dp = end,
    val underButtonsTop: Dp = top,
    /** Top of a centered header: beside the window buttons, or under them in a window too narrow for both. */
    val centeredTop: Dp = top,
    /** Top of a panel in the end corner, where Windows and Linux have their window buttons. */
    val endPanelTop: Dp = top,
    /** Bottom of a [GlassActionButton]: over the dock, and in line with the menu button, which has its own corner. */
    val actionBottom: Dp = bottom,
    /** Bottom of a list with a [GlassActionButton] over it: its last card can be scrolled clear of the button. */
    val bottomUnderAction: Dp = bottom
) {
    /**
     * Margins of a header with a title or a back button: it starts at the same edge as the content under it, below the
     * window buttons where those are at the start (macOS). Moved aside instead, a title would hang over the content.
     */
    val startHeader: PaddingValues
        get() = PaddingValues(start = start, top = underButtonsTop, end = headerEnd)

    /**
     * Side margin of a centered header. The window buttons stand on one side only, but both sides give way to them:
     * with different margins the center of the header would not be the center of the window.
     */
    val centeredSide: Dp
        get() = max(headerStart, headerEnd)

    /** The list brings its own margin. */
    val centeredHeader: PaddingValues
        get() = PaddingValues(start = centeredSide, top = centeredTop, end = centeredSide)

    val full: PaddingValues
        get() = PaddingValues(start = start, top = top, end = end, bottom = bottom)

    fun forList(gap: Dp): PaddingValues = PaddingValues(start = start, top = gap, end = end, bottom = bottom)
}

@Composable
fun rememberScreenPadding(gutter: Dp = AppTheme.padding.medium): ScreenPadding {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    val layoutDirection = LocalLayoutDirection.current
    val systemBars = WindowInsets.systemBars.asPaddingValues()
    // On its side the phone has the camera on one side edge and may have the navigation buttons on the other.
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val navigation = LocalNavigationPadding.current
        ?: PaddingValues(start = sides.calculateStartPadding(layoutDirection))
    val caption = LocalWindowCaption.current

    val start = gutter + navigation.calculateStartPadding(layoutDirection)
    val end = gutter + sides.calculateEndPadding(layoutDirection) + navigation.calculateEndPadding(layoutDirection)

    // Closer to the edge than the sides: the status bar above is a gap already.
    val top = max(appPadding.mediumSpecial, systemBars.calculateTopPadding() + appPadding.smallExtra) +
        navigation.calculateTopPadding()
    val underButtonsTop = max(top, caption.height + appPadding.small)
    // The three buttons of Windows on one side and the same room on the other leave a narrow window no search at all.
    val isCompact = rememberWindowType() == WindowType.Compact
    val hasRoomBesideButtons = caption.endWidth == 0.dp || !isCompact

    val edgeBottom = gutter + systemBars.calculateBottomPadding()
    val bottom = edgeBottom + navigation.calculateBottomPadding()
    val actionBottom = if (isCompact) bottom else edgeBottom
    // Window buttons at the start push a header down, and so does a window too narrow to step aside for them.
    val isUnderStartButtons = caption.startWidth > 0.dp || !hasRoomBesideButtons

    return ScreenPadding(
        start = start,
        top = top,
        end = end,
        bottom = bottom,
        actionBottom = actionBottom,
        bottomUnderAction = max(bottom, actionBottom + appSize.control.actionButton + appPadding.small),
        headerStart = if (hasRoomBesideButtons) max(start, caption.startWidth) else start,
        headerEnd = if (hasRoomBesideButtons) max(end, caption.endWidth) else end,
        underButtonsTop = if (isUnderStartButtons) underButtonsTop else top,
        centeredTop = if (hasRoomBesideButtons) top else underButtonsTop,
        endPanelTop = if (caption.endWidth > 0.dp) underButtonsTop else top
    )
}