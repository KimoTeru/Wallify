package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable

/** In the narrowest window too: two tiles and the one that leads to the rest. */
private const val MIN_TILES = 3

private const val ACTION_MAX_LINES = 2

/** Rows from edge to edge, no tile is past it; the tiles of a shorter last row share the whole width too. */
@Composable
internal fun TileGrid(
    count: Int,
    inRow: Int,
    tileHeight: Dp,
    tile: @Composable (modifier: Modifier, index: Int) -> Unit
) {
    val appSize = AppTheme.size

    val spacing = Arrangement.spacedBy(appSize.photoGrid.spacing)

    Column(verticalArrangement = spacing) {
        List(count) { index -> index }.chunked(inRow).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tileHeight),
                horizontalArrangement = spacing
            ) {
                row.forEach { index ->
                    tile(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        index
                    )
                }
            }
        }
    }
}

/** A tile that leads to the ones that are not shown. */
@Composable
internal fun ActionTile(
    modifier: Modifier = Modifier,
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier
            .background(appColor.glass.sub)
            .debouncedClickable(role = Role.Button, pressedScale = PRESSED_CARD_SCALE, onClick = onClick)
            .padding(appPadding.small),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()

        Text(
            text = text,
            style = appTypography.h6.semiBold,
            color = appColor.text.title,
            textAlign = TextAlign.Center,
            maxLines = ACTION_MAX_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The tiles are as wide as the window; its edge that is dragged composes them anew only when their number changes. */
@Composable
internal fun rememberTilesInRow(minTileWidth: Dp): Int {
    val appSize = AppTheme.size

    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current

    val tiles by remember(density, windowInfo, appSize, minTileWidth) {
        derivedStateOf {
            val windowWidth = with(density) { windowInfo.containerSize.width.toDp() }
            val spacing = appSize.photoGrid.spacing

            ((windowWidth + spacing) / (minTileWidth + spacing)).toInt().coerceAtLeast(MIN_TILES)
        }
    }

    return tiles
}