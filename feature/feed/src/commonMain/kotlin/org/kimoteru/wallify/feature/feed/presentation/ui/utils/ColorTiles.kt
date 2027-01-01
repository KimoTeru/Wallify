package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.photo.PhotoColorTile
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** All the colors are in view: what does not fit into a row goes to the next one, not past the edge. */
@Composable
internal fun ColorTiles(
    colors: List<PhotoColorUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val maxInRow = rememberTilesInRow(minTileWidth = appSize.showcase.color.width)

    TileGrid(
        count = colors.size,
        inRow = evenRowSize(count = colors.size, maxInRow = maxInRow),
        tileHeight = appSize.showcase.color.height
    ) { modifier, index ->
        val color = colors[index]

        PhotoColorTile(
            modifier = modifier,
            color = color,
            onClick = { obtainEvent(UiEvent.OpenColor(color.toDomain())) }
        )
    }
}

/** As few rows as possible and about the same number in each: 11 by 10 are 6 and 5, not 10 and 1. */
internal fun evenRowSize(count: Int, maxInRow: Int): Int {
    val rowCount = count.dividedUp(maxInRow).coerceAtLeast(1)

    return count.dividedUp(rowCount).coerceAtLeast(1)
}

private fun Int.dividedUp(by: Int): Int = (this + by - 1) / by