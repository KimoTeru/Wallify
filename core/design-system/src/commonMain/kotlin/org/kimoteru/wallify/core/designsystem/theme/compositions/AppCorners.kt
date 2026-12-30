package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The screens use one hierarchy of three steps and a capsule, the steps of Material 3: [panel] for what floats over a
 * screen (a sheet, a dialog, the menu, a panel over a photo), [medium] for a card, a text field and a choice, [small]
 * for a tile inside a card. What has one line (a button, a chip, the search, tabs) is a capsule; [large] is the same
 * for a control 48 high whose text may take two lines.
 *
 * The steps fit into each other: a corner inside a rounded surface is its own corner minus the gap to the edge, or the
 * two curves do not run in parallel. A panel with a gap of `padding.mediumSpecial` (12) holds cards: 28 - 12 = 16.
 */
data class AppCorners(
    val smallSpecial: Dp = 4.dp,
    val small: Dp = 8.dp,
    val mediumSpecial: Dp = 12.dp,
    val medium: Dp = 16.dp,
    val largeSpecial: Dp = 22.dp,
    val large: Dp = 24.dp,
    val panel: Dp = 28.dp
)

/** Radii of the theme in the composition, read through `AppTheme.corner`. */
val LocalCorners = staticCompositionLocalOf { AppCorners() }