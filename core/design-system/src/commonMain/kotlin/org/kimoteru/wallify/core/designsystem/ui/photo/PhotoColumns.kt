package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.PhotoGridSize
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType

/**
 * Number of columns for [mode]: the user's choice, or by the window. The width of a large window is read in a derived
 * state, so dragging its edge composes the grid again only when a column is added or removed, not on every pixel.
 */
@Composable
internal fun rememberPhotoColumns(mode: PhotoGridMode): Int {
    val appSize = AppTheme.size

    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val windowType = rememberWindowType()
    val chosenColumns = LocalPhotoGridColumns.current

    val expandedColumns by remember(density, windowInfo, appSize) {
        derivedStateOf {
            // The mosaic is as wide as the window: the rail floats over it.
            val windowWidth = with(density) { windowInfo.containerSize.width.toDp() }
            appSize.photoGrid.columnsFor(width = windowWidth, gap = appSize.photoGrid.spacing)
        }
    }

    return when (mode) {
        PhotoGridMode.List -> when (windowType) {
            WindowType.Compact -> appSize.photoGrid.listColumns
            WindowType.Medium, WindowType.Expanded -> appSize.photoGrid.listWideColumns
        }

        PhotoGridMode.Masonry, PhotoGridMode.Grid -> chosenColumns ?: when (windowType) {
            WindowType.Compact -> appSize.photoGrid.compactColumns
            WindowType.Medium -> appSize.photoGrid.mediumColumns
            WindowType.Expanded -> expandedColumns
        }
    }
}

/** As many cards of [PhotoGridSize.minCardWidth] with a [gap] between them as fit in [width] of a large window. */
internal fun PhotoGridSize.columnsFor(width: Dp, gap: Dp): Int =
    maxOf(expandedColumns, ((width + gap) / (minCardWidth + gap)).toInt())